package com.zkx.fsrsvocab.modules.ws.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.zkx.fsrsvocab.common.api.ErrorCode;
import com.zkx.fsrsvocab.common.exception.BizException;
import com.zkx.fsrsvocab.modules.study.dto.HeatmapPointResp;
import com.zkx.fsrsvocab.modules.study.dto.StudyGradeReq;
import com.zkx.fsrsvocab.modules.study.dto.StudyGradeResp;
import com.zkx.fsrsvocab.modules.study.dto.StudyGroupResp;
import com.zkx.fsrsvocab.modules.study.dto.StudySummaryResp;
import com.zkx.fsrsvocab.modules.study.dto.TodayStatsResp;
import com.zkx.fsrsvocab.modules.study.service.StatsService;
import com.zkx.fsrsvocab.modules.study.service.StudyService;
import com.zkx.fsrsvocab.modules.study.service.StudySummaryService;
import com.zkx.fsrsvocab.modules.auth.dto.UpdateUserSettingsReq;
import com.zkx.fsrsvocab.modules.auth.dto.UserSettingsResp;
import com.zkx.fsrsvocab.modules.auth.service.UserSettingsService;
import com.zkx.fsrsvocab.modules.ws.model.WsCommandType;
import com.zkx.fsrsvocab.modules.ws.model.WsEnvelope;
import com.zkx.fsrsvocab.modules.ws.model.WsErrorPayload;
import com.zkx.fsrsvocab.modules.ws.model.WsEventType;
import com.zkx.fsrsvocab.modules.ws.service.WsBroadcaster;
import com.zkx.fsrsvocab.modules.wordbook.service.WordbookService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;

import org.springframework.stereotype.Controller;
import org.springframework.util.StringUtils;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.security.Principal;

/**
 * 学习会话 WebSocket 最小闭环（Batch 2）。
 *
 * 目标：
 * - 客户端发送到：/app/command
 * - 服务端领域事件广播到（同一用户、所有会话）：/user/queue/events
 * - 命令回复（ACK/ERROR 等）发往：/user/queue/reply（仅发起会话）
 *
 * 约定：
 * - 复用现有 StudyService 业务逻辑，不修改事务/幂等/锁。
 * - 所有业务失败须映射为 ERROR 信封，不得抛异常打断 WS 会话。
 */
@Slf4j
@Controller
@RequiredArgsConstructor
@SuppressWarnings("null")
public class WsCommandController {

    private static final int DEFAULT_HEATMAP_DAYS = 365;
    private static final int MIN_HEATMAP_DAYS = 7;
    private static final int MAX_HEATMAP_DAYS = 730;
    private static final String INTERNAL_ERROR_CODE = "INTERNAL_ERROR";
    private static final String INTERNAL_ERROR_MESSAGE = "Internal server error";
    private static final int MAX_LOG_PAYLOAD_LEN = 512;

    private final WsBroadcaster wsBroadcaster;
    private final StudyService studyService;
    private final StudySummaryService studySummaryService;
    private final StatsService statsService;
    private final UserSettingsService userSettingsService;
    private final WordbookService wordbookService;
    private final ObjectMapper objectMapper;

    @MessageMapping("/command")
    public void handle(@Payload WsEnvelope<Object> cmd, Principal principal,
            @Header("simpSessionId") String sessionId) {
        long now = System.currentTimeMillis();
        String requestId = (cmd != null) ? cmd.getRequestId() : null;
        String type = (cmd != null) ? cmd.getType() : null;
        log.info("WS command received: type={}, requestId={}, sessionId={}", type, requestId, sessionId);

        Long userId = resolveUserId(principal);
        if (userId == null) {
            String userKey = (principal != null) ? principal.getName() : null;
            if (StringUtils.hasText(userKey)) {
                sendBizErrorToSession(userKey, sessionId, ErrorCode.AUTH_UNAUTHORIZED,
                        ErrorCode.AUTH_UNAUTHORIZED.getMessage(), requestId, now);
            } else {
                log.warn("WS command rejected: unauthenticated session, sessionId={}", sessionId);
            }
            return;
        }
        String userKey = String.valueOf(userId);

        if (!StringUtils.hasText(type)) {
            sendBizErrorToSession(userKey, sessionId, ErrorCode.PARAM_ERROR, "Missing type", requestId, now);
            return;
        }

        WsCommandType commandType;
        try {
            commandType = WsCommandType.valueOf(type);
        } catch (IllegalArgumentException e) {
            sendBizErrorToSession(userKey, sessionId, ErrorCode.PARAM_ERROR, "Unknown command type: " + type, requestId,
                    now);
            return;
        }

        try {
            switch (commandType) {
                case STUDY_SYNC -> {
                    String syncType = resolveStudySyncType(cmd);
                    StudyGroupResp group = studyService.getCurrentGroup(userId, syncType);
                    broadcastStudyState(userKey, requestId, now, group);
                    wsBroadcaster.replyAckNow(userKey, sessionId, commandType, requestId, group);
                }
                case STUDY_START_NEW -> {
                    StudyGroupResp group = studyService.startNewGroup(userId);
                    wsBroadcaster.broadcastStudyStateAfterCommit(userId, requestId, group);
                    wsBroadcaster.replyAckAfterCommit(userKey, sessionId, commandType, requestId, group);
                }
                case STUDY_START_REVIEW -> {
                    StudyGroupResp group = studyService.startReviewGroup(userId);
                    wsBroadcaster.broadcastStudyStateAfterCommit(userId, requestId, group);
                    wsBroadcaster.replyAckAfterCommit(userKey, sessionId, commandType, requestId, group);
                }
                case STUDY_GRADE -> handleStudyGrade(userId, userKey, sessionId, cmd, requestId, now);
                case DASHBOARD_SYNC -> {
                    handleDashboardSync(userId, userKey, sessionId, cmd, requestId, now);
                    wsBroadcaster.replyAckNow(userKey, sessionId, commandType, requestId);
                }
                case SETTINGS_SYNC -> handleSettingsSync(userId, userKey, sessionId, requestId);
                case SETTINGS_UPDATE -> handleSettingsUpdate(userId, userKey, sessionId, cmd, requestId, now);
                case WORDBOOK_SWITCH -> handleWordbookSwitch(userId, userKey, sessionId, cmd, requestId, now);
                default -> sendErrorToSession(userKey, sessionId, "NOT_IMPLEMENTED", "Command not implemented: " + type,
                        requestId, now);
            }
        } catch (BizException be) {
            ErrorCode ec = be.getErrorCode() != null ? be.getErrorCode() : ErrorCode.SYSTEM_ERROR;
            // 使用 BizException 中的消息（设计上已做脱敏）
            sendBizErrorToSession(userKey, sessionId, ec, be.getMessage(), requestId, now);
        } catch (Exception e) {
            log.error("WS command failed: type={}, userId={}, requestId={}", type, userKey, requestId, e);
            // 不向客户端暴露内部异常细节
            sendErrorToSession(userKey, sessionId, INTERNAL_ERROR_CODE, INTERNAL_ERROR_MESSAGE, requestId, now);
        }
    }

    private void handleSettingsSync(Long userId, String userKey, String sessionId, String requestId) {
        // settings.get() 可能触发 getOrCreate 写入；广播须在事务提交后执行
        UserSettingsResp settings = userSettingsService.get(userId);
        wsBroadcaster.broadcastSettingsUpdatedAfterCommit(userId, requestId, settings);
        wsBroadcaster.replyAckAfterCommit(userKey, sessionId, WsCommandType.SETTINGS_SYNC, requestId, settings);
    }

    private void handleSettingsUpdate(Long userId, String userKey, String sessionId, WsEnvelope<Object> cmd,
            String requestId, long now) {
        if (cmd == null || cmd.getPayload() == null) {
            sendBizErrorToSession(userKey, sessionId, ErrorCode.PARAM_ERROR, "Missing payload for SETTINGS_UPDATE",
                    requestId, now);
            return;
        }

        UpdateUserSettingsReq req;
        try {
            req = objectMapper.convertValue(cmd.getPayload(), UpdateUserSettingsReq.class);
        } catch (Exception e) {
            sendBizErrorToSession(userKey, sessionId, ErrorCode.PARAM_ERROR, "Invalid payload for SETTINGS_UPDATE",
                    requestId, now);
            return;
        }

        UserSettingsResp settings = userSettingsService.update(userId, req);
        wsBroadcaster.broadcastSettingsUpdatedAfterCommit(userId, requestId, settings);
        wsBroadcaster.replyAckAfterCommit(userKey, sessionId, WsCommandType.SETTINGS_UPDATE, requestId, settings);
    }

    private void handleWordbookSwitch(Long userId, String userKey, String sessionId, WsEnvelope<Object> cmd,
            String requestId, long now) {
        if (cmd == null || cmd.getPayload() == null) {
            sendBizErrorToSession(userKey, sessionId, ErrorCode.PARAM_ERROR, "Missing payload for WORDBOOK_SWITCH",
                    requestId, now);
            return;
        }

        WordbookSwitchReq req;
        try {
            req = objectMapper.convertValue(cmd.getPayload(), WordbookSwitchReq.class);
        } catch (Exception e) {
            sendBizErrorToSession(userKey, sessionId, ErrorCode.PARAM_ERROR, "Invalid payload for WORDBOOK_SWITCH",
                    requestId, now);
            return;
        }

        if (req.getWordbookId() == null || req.getWordbookId() <= 0) {
            sendBizErrorToSession(userKey, sessionId, ErrorCode.PARAM_ERROR, "wordbookId is required", requestId, now);
            return;
        }

        Long wordbookId = req.getWordbookId();

        // 事务在 Service 层；WsBroadcaster 保证在提交后推送，避免过早推送
        wordbookService.switchWordbook(userId, wordbookId);
        wsBroadcaster.broadcastWordbookSwitchedBundleAfterCommit(userId, requestId, wordbookId);
        // ACK 仅返回关键信息，便于客户端立即确认成功
        Map<String, Object> ackData = new LinkedHashMap<>();
        ackData.put("wordbookId", wordbookId);
        wsBroadcaster.replyAckAfterCommit(userKey, sessionId, WsCommandType.WORDBOOK_SWITCH, requestId, ackData);
    }

    private void handleDashboardSync(Long userId, String userKey, String sessionId, WsEnvelope<Object> cmd,
            String requestId, long now) {
        DashboardSyncReq req = null;
        if (cmd != null && cmd.getPayload() != null) {
            try {
                req = objectMapper.convertValue(cmd.getPayload(), DashboardSyncReq.class);
            } catch (Exception e) {
                String payloadSnippet = sanitizePayload(cmd.getPayload());
                log.warn("WS DASHBOARD_SYNC payload parse failed: userKey={}, sessionId={}, requestId={}, payload={}",
                        userKey, sessionId, requestId, payloadSnippet);
            }
        }

        Integer daysRaw = (req != null) ? req.getDays() : null;
        int days = (daysRaw != null) ? daysRaw : DEFAULT_HEATMAP_DAYS;
        if (days < MIN_HEATMAP_DAYS) {
            days = MIN_HEATMAP_DAYS;
        } else if (days > MAX_HEATMAP_DAYS) {
            days = MAX_HEATMAP_DAYS;
        }

        Long wordbookId = (req != null) ? req.getWordbookId() : null;

        // 复用现有服务，无业务逻辑变更
        StudySummaryResp summary = studySummaryService.getSummary(userId, wordbookId);
        TodayStatsResp today = statsService.getTodayStats(userId);
        List<HeatmapPointResp> points = statsService.getHeatmap(userId, days);

        broadcastDashboardState(userKey, requestId, now, summary, today);
        broadcastHeatmapFull(userKey, requestId, now, days, points);
    }

    private void handleStudyGrade(Long userId, String userKey, String sessionId, WsEnvelope<Object> cmd,
            String envelopeRequestId, long now) {
        // 将 payload 解析为 StudyGradeReq
        if (cmd == null || cmd.getPayload() == null) {
            sendBizErrorToSession(userKey, sessionId, ErrorCode.PARAM_ERROR, "Missing payload for STUDY_GRADE",
                    envelopeRequestId, now);
            return;
        }

        StudyGradeReq req;
        try {
            req = objectMapper.convertValue(cmd.getPayload(), StudyGradeReq.class);
        } catch (Exception e) {
            sendBizErrorToSession(userKey, sessionId, ErrorCode.PARAM_ERROR, "Invalid payload for STUDY_GRADE",
                    envelopeRequestId, now);
            return;
        }

        // requestId 必填，用于幂等
        String reqId = req.getRequestId();
        if (!StringUtils.hasText(reqId) && StringUtils.hasText(envelopeRequestId)) {
            reqId = envelopeRequestId;
            req.setRequestId(reqId);
        }
        if (!StringUtils.hasText(reqId)) {
            sendBizErrorToSession(userKey, sessionId, ErrorCode.REQUEST_ID_REQUIRED,
                    ErrorCode.REQUEST_ID_REQUIRED.getMessage(), envelopeRequestId, now);
            return;
        }
        if (StringUtils.hasText(envelopeRequestId) && !reqId.equals(envelopeRequestId)) {
            sendBizErrorToSession(userKey, sessionId, ErrorCode.PARAM_ERROR,
                    "requestId mismatch between envelope and payload", envelopeRequestId, now);
            return;
        }

        if (req.getWordId() == null) {
            sendBizErrorToSession(userKey, sessionId, ErrorCode.PARAM_ERROR, "wordId is required", reqId, now);
            return;
        }
        if (req.getGrade() == null) {
            sendBizErrorToSession(userKey, sessionId, ErrorCode.PARAM_ERROR, "grade is required", reqId, now);
            return;
        }

        int rating = req.getGrade();
        if (rating < 1 || rating > 4) {
            sendBizErrorToSession(userKey, sessionId, ErrorCode.INVALID_GRADE, "grade must be in [1..4]", reqId, now);
            return;
        }

        // 复用现有服务，幂等与锁逻辑不变
        StudyGradeResp gradeResp = studyService.submitGrade(
                userId,
                reqId,
                req.getWordId(),
                rating,
                req.getReviewDurationMs());

        // 约定：所有写结果广播必须在事务提交后执行，afterCommit 调度统一由 WsBroadcaster 负责
        wsBroadcaster.broadcastStudyGradeBundleAfterCommit(userId, sessionId, reqId, gradeResp, rating);
    }

    private void broadcastStudyState(String userKey, String requestId, long now, StudyGroupResp group) {
        WsEnvelope<StudyGroupResp> stateEvent = WsEnvelope.event(WsEventType.STUDY_STATE.name(), requestId, now, group);
        wsBroadcaster.broadcastEventNow(userKey, stateEvent);
    }

    private void broadcastDashboardState(String userKey, String requestId, long now, StudySummaryResp summary,
            TodayStatsResp today) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("summary", summary);
        payload.put("today", today);
        payload.put("ts", now);

        WsEnvelope<Map<String, Object>> event = WsEnvelope.event(WsEventType.DASHBOARD_STATE.name(), requestId, now,
                payload);
        wsBroadcaster.broadcastEventNow(userKey, event);
    }

    private void broadcastHeatmapFull(String userKey, String requestId, long now, int days,
            List<HeatmapPointResp> points) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("days", days);
        payload.put("points", points);
        payload.put("ts", now);

        WsEnvelope<Map<String, Object>> event = WsEnvelope.event(WsEventType.HEATMAP_FULL.name(), requestId, now,
                payload);
        wsBroadcaster.broadcastEventNow(userKey, event);
    }

    /** STUDY_SYNC 的 payload 中 type 为 NEW/REVIEW 时按类型取当前组，否则不区分类型 */
    private String resolveStudySyncType(WsEnvelope<Object> cmd) {
        if (cmd == null || cmd.getPayload() == null) {
            return null;
        }
        Object p = cmd.getPayload();
        if (!(p instanceof Map)) {
            return null;
        }
        Object t = ((Map<?, ?>) p).get("type");
        if (t == null) {
            return null;
        }
        String s = t.toString().trim().toUpperCase();
        return "NEW".equals(s) || "REVIEW".equals(s) ? s : null;
    }

    private Long resolveUserId(Principal principal) {
        if (principal != null && StringUtils.hasText(principal.getName())) {
            return parseUserId(principal.getName());
        }
        return null;
    }

    private Long parseUserId(String name) {
        try {
            return Long.parseLong(name);
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * Send ERROR envelope ONLY to the initiating WS session, to avoid one client's
     * parameter error
     * impacting other devices' UI.
     */
    private void sendBizErrorToSession(String userKey, String sessionId, ErrorCode ec, String message, String requestId,
            long now) {
        String codeStr = String.valueOf(ec.getCode());
        sendErrorToSession(userKey, sessionId, codeStr, message != null ? message : ec.getMessage(), requestId, now);
    }

    private void sendErrorToSession(String userKey, String sessionId, String errorCode, String message,
            String requestId, long now) {
        WsErrorPayload payload = WsErrorPayload.builder()
                .errorCode(errorCode)
                .message(message)
                .requestId(requestId)
                .ts(now)
                .build();

        WsEnvelope<WsErrorPayload> event = WsEnvelope.event(WsEventType.ERROR.name(), requestId, now, payload);
        wsBroadcaster.replyToSessionNow(userKey, sessionId, event);
    }

    private String sanitizePayload(Object payload) {
        if (payload == null) {
            return "null";
        }
        String raw;
        try {
            raw = objectMapper.writeValueAsString(payload);
        } catch (Exception e) {
            raw = String.valueOf(payload);
        }
        String masked = raw
                .replaceAll("(?i)(\"?token\"?\\s*[:=]\\s*\")([^\"]+)(\")", "$1***$3")
                .replaceAll("(?i)(\"?password\"?\\s*[:=]\\s*\")([^\"]+)(\")", "$1***$3")
                .replaceAll("(?i)(\"?email\"?\\s*[:=]\\s*\")([^\"]+)(\")", "$1***$3");
        if (masked.length() > MAX_LOG_PAYLOAD_LEN) {
            return masked.substring(0, MAX_LOG_PAYLOAD_LEN) + "...(truncated)";
        }
        return masked;
    }

    /**
     * DASHBOARD_SYNC 的请求负载（Batch 3）；所有字段可选。
     */
    @lombok.Data
    private static class DashboardSyncReq {
        private Integer days;
        private Long wordbookId;
    }

    @lombok.Data
    private static class WordbookSwitchReq {
        private Long wordbookId;
    }
}
