package com.zkx.fsrsvocab.modules.ws.service;

import com.zkx.fsrsvocab.common.tx.TxAfterCommit;
import com.zkx.fsrsvocab.modules.study.dto.HeatmapPointResp;
import com.zkx.fsrsvocab.modules.study.dto.StudyGradeResp;
import com.zkx.fsrsvocab.modules.study.dto.StudyGroupResp;
import com.zkx.fsrsvocab.modules.study.dto.StudySummaryResp;
import com.zkx.fsrsvocab.modules.study.dto.TodayStatsResp;
import com.zkx.fsrsvocab.modules.study.service.StatsService;
import com.zkx.fsrsvocab.modules.study.service.StudyService;
import com.zkx.fsrsvocab.modules.study.service.StudySummaryService;
import com.zkx.fsrsvocab.modules.auth.dto.UserSettingsResp;
import com.zkx.fsrsvocab.modules.ws.model.WsCommandType;
import com.zkx.fsrsvocab.modules.ws.model.WsDestinations;
import com.zkx.fsrsvocab.modules.ws.model.WsEnvelope;
import com.zkx.fsrsvocab.modules.ws.model.WsEventType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * M4 WebSocket 消息统一广播入口。
 *
 * <p>
 * 约定（Batch 6A）：
 * <ul>
 * <li>领域广播事件 -> {@link WsDestinations#USER_QUEUE_EVENTS}（同一用户所有会话）</li>
 * <li>命令回复（ACK/ERROR/NOT_IMPLEMENTED）-> {@link WsDestinations#USER_QUEUE_REPLY}（按会话）</li>
 * <li>所有与写相关的广播必须通过 {@link TxAfterCommit} 调度</li>
 * </ul>
 */
@Slf4j
@Component
@RequiredArgsConstructor
@SuppressWarnings("null")
public class WsBroadcaster {

    private static final int DEFAULT_HEATMAP_DAYS = 365;
    private static final int MIN_HEATMAP_DAYS = 7;
    private static final int MAX_HEATMAP_DAYS = 730;

    private final SimpMessagingTemplate messagingTemplate;
    private final StudyService studyService;
    private final StudySummaryService studySummaryService;
    private final StatsService statsService;

    public void broadcastEventNow(@org.springframework.lang.NonNull String userKey,
            @org.springframework.lang.NonNull Object envelope) {
        if (!StringUtils.hasText(userKey) || envelope == null) {
            return;
        }
        messagingTemplate.convertAndSendToUser(userKey, WsDestinations.USER_QUEUE_EVENTS, envelope);
    }

    public void broadcastEventAfterCommit(@org.springframework.lang.NonNull String userKey,
            @org.springframework.lang.NonNull Object envelope) {
        TxAfterCommit.run(() -> broadcastEventNow(userKey, envelope));
    }

    /**
     * 回复到发起命令的会话。直接发往 SimpleBroker 已解析目标 /queue/reply-user{sessionId}，
     * 与 DefaultUserDestinationResolver.getTargetDestination 格式一致，确保只投递到该会话。
     */
    public void replyToSessionNow(@org.springframework.lang.NonNull String userKey,
            @org.springframework.lang.NonNull String sessionId, @org.springframework.lang.NonNull Object envelope) {
        if (!StringUtils.hasText(userKey) || envelope == null) {
            log.warn("Skip reply: missing userKey or envelope. userKey={}", userKey);
            return;
        }
        if (!StringUtils.hasText(sessionId)) {
            log.warn("Skip reply: missing sessionId. userKey={}", userKey);
            return;
        }
        log.info("WS replyToSession: userKey={}, sessionId={}", userKey, sessionId);
        try {
            String brokerDest = WsDestinations.USER_QUEUE_REPLY + "-user" + sessionId;
            messagingTemplate.convertAndSend(brokerDest, envelope);
        } catch (Exception e) {
            log.error("WS replyToSession failed: userKey={}, sessionId={}", userKey, sessionId, e);
            throw e;
        }
    }

    public void replyToSessionAfterCommit(@org.springframework.lang.NonNull String userKey,
            @org.springframework.lang.NonNull String sessionId, @org.springframework.lang.NonNull Object envelope) {
        TxAfterCommit.run(() -> replyToSessionNow(userKey, sessionId, envelope));
    }

    /**
     * ACK reply to initiating session ONLY.
     *
     * <p>
     * HARD RULE: ACK must never go to {@code events} stream.
     */
    public void replyAckNow(@org.springframework.lang.NonNull String userKey,
            @org.springframework.lang.NonNull String sessionId, WsCommandType commandType, String requestId,
            Object data) {
        if (commandType == null) {
            return;
        }
        long now = System.currentTimeMillis();
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("command", commandType.name());
        payload.put("ts", now);
        if (data != null) {
            payload.put("data", data);
        }
        WsEnvelope<Map<String, Object>> ack = WsEnvelope.event(WsEventType.ACK.name(), requestId, now, payload);
        replyToSessionNow(userKey, sessionId, ack);
    }

    // 重载：无 payload，兼容旧调用
    public void replyAckNow(@org.springframework.lang.NonNull String userKey,
            @org.springframework.lang.NonNull String sessionId, WsCommandType commandType, String requestId) {
        replyAckNow(userKey, sessionId, commandType, requestId, null);
    }

    public void replyAckAfterCommit(@org.springframework.lang.NonNull String userKey,
            @org.springframework.lang.NonNull String sessionId, WsCommandType commandType, String requestId,
            Object data) {
        TxAfterCommit.run(() -> replyAckNow(userKey, sessionId, commandType, requestId, data));
    }

    public void replyAckAfterCommit(@org.springframework.lang.NonNull String userKey,
            @org.springframework.lang.NonNull String sessionId, WsCommandType commandType, String requestId) {
        replyAckAfterCommit(userKey, sessionId, commandType, requestId, null);
    }

    /**
     * SETTINGS_UPDATED 广播（在事务提交后执行）。
     */
    public void broadcastSettingsUpdatedAfterCommit(Long userId, String requestId, UserSettingsResp settings) {
        if (userId == null) {
            return;
        }
        String userKey = String.valueOf(userId);
        TxAfterCommit.run(() -> {
            long now = System.currentTimeMillis();
            WsEnvelope<UserSettingsResp> event = WsEnvelope.event(WsEventType.SETTINGS_UPDATED.name(), requestId, now,
                    settings);
            messagingTemplate.convertAndSendToUser(userKey, WsDestinations.USER_QUEUE_EVENTS, event);

            StudyGroupResp group = studyService.getCurrentGroup(userId);
            WsEnvelope<StudyGroupResp> studyState = WsEnvelope.event(WsEventType.STUDY_STATE.name(), requestId, now,
                    group);
            messagingTemplate.convertAndSendToUser(userKey, WsDestinations.USER_QUEUE_EVENTS, studyState);

            StudySummaryResp summary = studySummaryService.getSummary(userId,
                    settings != null ? settings.getCurrentWordbookId() : null);
            TodayStatsResp today = statsService.getTodayStats(userId);
            Map<String, Object> dashboardPayload = new LinkedHashMap<>();
            dashboardPayload.put("summary", summary);
            dashboardPayload.put("today", today);
            dashboardPayload.put("ts", now);
            WsEnvelope<Map<String, Object>> dashboardEvent = WsEnvelope.event(WsEventType.DASHBOARD_STATE.name(),
                    requestId, now, dashboardPayload);
            messagingTemplate.convertAndSendToUser(userKey, WsDestinations.USER_QUEUE_EVENTS, dashboardEvent);
        });
    }

    /**
     * STUDY_STATE broadcast (after-commit).
     */
    public void broadcastStudyStateAfterCommit(Long userId, String requestId, StudyGroupResp group) {
        if (userId == null) {
            return;
        }
        String userKey = String.valueOf(userId);
        TxAfterCommit.run(() -> {
            long now = System.currentTimeMillis();
            WsEnvelope<StudyGroupResp> event = WsEnvelope.event(WsEventType.STUDY_STATE.name(), requestId, now, group);
            messagingTemplate.convertAndSendToUser(userKey, WsDestinations.USER_QUEUE_EVENTS, event);
        });
    }

    /**
     * STUDY_GRADE bundle (after-commit):
     * <ul>
     * <li>events: STUDY_GRADE_RESULT</li>
     * <li>events: STUDY_STATE (authoritative snapshot after commit)</li>
     * <li>events: WORD_STATE_PATCH</li>
     * <li>events: HEATMAP_POINT_PATCH (today only)</li>
     * <li>events: DASHBOARD_STATE (summary + today)</li>
     * <li>reply: ACK（仅发起会话）</li>
     * </ul>
     */
    public void broadcastStudyGradeBundleAfterCommit(Long userId,
            String sessionId,
            String requestId,
            StudyGradeResp gradeResp,
            int grade) {
        if (userId == null || gradeResp == null) {
            return;
        }
        String userKey = String.valueOf(userId);
        TxAfterCommit.run(() -> {
            long now = System.currentTimeMillis();

            // 1) STUDY_GRADE_RESULT
            WsEnvelope<StudyGradeResp> gradeEvent = WsEnvelope.event(WsEventType.STUDY_GRADE_RESULT.name(), requestId,
                    now, gradeResp);
            messagingTemplate.convertAndSendToUser(userKey, WsDestinations.USER_QUEUE_EVENTS, gradeEvent);

            // 2) STUDY_STATE snapshot (after commit)
            StudyGroupResp group = studyService.getCurrentGroup(userId);
            WsEnvelope<StudyGroupResp> stateEvent = WsEnvelope.event(WsEventType.STUDY_STATE.name(), requestId, now,
                    group);
            messagingTemplate.convertAndSendToUser(userKey, WsDestinations.USER_QUEUE_EVENTS, stateEvent);

            // 3) WORD_STATE_PATCH
            Map<String, Object> wordPatch = new LinkedHashMap<>();
            wordPatch.put("wordId", gradeResp.getWordId());
            wordPatch.put("prevStatus", gradeResp.getPrevStatus());
            wordPatch.put("nextStatus", gradeResp.getNextStatus());
            wordPatch.put("dueAt", gradeResp.getDueAt());
            wordPatch.put("grade", grade);
            wordPatch.put("reviewedAtTs", now);
            WsEnvelope<Map<String, Object>> wordPatchEvent = WsEnvelope.event(WsEventType.WORD_STATE_PATCH.name(),
                    requestId, now, wordPatch);
            messagingTemplate.convertAndSendToUser(userKey, WsDestinations.USER_QUEUE_EVENTS, wordPatchEvent);

            // 4) HEATMAP_POINT_PATCH (today)
            TodayStatsResp today = statsService.getTodayStats(userId);
            int newDone = today != null && today.getNewDone() != null ? today.getNewDone() : 0;
            int reviewDone = today != null && today.getReviewDone() != null ? today.getReviewDone() : 0;
            Map<String, Object> heatmapPoint = new LinkedHashMap<>();
            if (today != null) {
                heatmapPoint.put("statDate", today.getStatDate());
                heatmapPoint.put("againCount", today.getAgainCount());
                heatmapPoint.put("hardCount", today.getHardCount());
                heatmapPoint.put("goodCount", today.getGoodCount());
                heatmapPoint.put("easyCount", today.getEasyCount());
            }
            heatmapPoint.put("newDone", newDone);
            heatmapPoint.put("reviewDone", reviewDone);
            heatmapPoint.put("totalDone", newDone + reviewDone);
            heatmapPoint.put("ts", now);
            WsEnvelope<Map<String, Object>> heatmapPointEvent = WsEnvelope.event(WsEventType.HEATMAP_POINT_PATCH.name(),
                    requestId, now, heatmapPoint);
            messagingTemplate.convertAndSendToUser(userKey, WsDestinations.USER_QUEUE_EVENTS, heatmapPointEvent);

            // 5) DASHBOARD_STATE (summary + today)
            StudySummaryResp summary = studySummaryService.getSummary(userId);
            Map<String, Object> dashboardPayload = new LinkedHashMap<>();
            dashboardPayload.put("summary", summary);
            dashboardPayload.put("today", today);
            dashboardPayload.put("ts", now);
            WsEnvelope<Map<String, Object>> dashboardEvent = WsEnvelope.event(WsEventType.DASHBOARD_STATE.name(),
                    requestId, now, dashboardPayload);
            messagingTemplate.convertAndSendToUser(userKey, WsDestinations.USER_QUEUE_EVENTS, dashboardEvent);

            // 6）ACK（仅发往 reply 流）
            replyAckNow(userKey, sessionId, WsCommandType.STUDY_GRADE, requestId, gradeResp);
        });
    }

    /**
     * WORDBOOK_SWITCHED + DASHBOARD_STATE + HEATMAP_FULL 组合广播（在事务提交后执行）。
     */
    public void broadcastWordbookSwitchedBundleAfterCommit(Long userId, String requestId, Long wordbookId) {
        if (userId == null || wordbookId == null) {
            return;
        }
        String userKey = String.valueOf(userId);
        TxAfterCommit.run(() -> {
            long now = System.currentTimeMillis();

            // 1) WORDBOOK_SWITCHED
            Map<String, Object> switched = new LinkedHashMap<>();
            switched.put("wordbookId", wordbookId);
            switched.put("ts", now);
            WsEnvelope<Map<String, Object>> switchedEvent = WsEnvelope.event(WsEventType.WORDBOOK_SWITCHED.name(),
                    requestId, now, switched);
            messagingTemplate.convertAndSendToUser(userKey, WsDestinations.USER_QUEUE_EVENTS, switchedEvent);

            // 2) STUDY_STATE snapshot
            StudyGroupResp group = studyService.getCurrentGroup(userId);
            WsEnvelope<StudyGroupResp> stateEvent = WsEnvelope.event(WsEventType.STUDY_STATE.name(), requestId, now,
                    group);
            messagingTemplate.convertAndSendToUser(userKey, WsDestinations.USER_QUEUE_EVENTS, stateEvent);

            // 3) DASHBOARD_STATE (summary + today)
            StudySummaryResp summary = studySummaryService.getSummary(userId, wordbookId);
            TodayStatsResp today = statsService.getTodayStats(userId);
            Map<String, Object> dashboardPayload = new LinkedHashMap<>();
            dashboardPayload.put("summary", summary);
            dashboardPayload.put("today", today);
            dashboardPayload.put("ts", now);
            WsEnvelope<Map<String, Object>> dashboardEvent = WsEnvelope.event(WsEventType.DASHBOARD_STATE.name(),
                    requestId, now, dashboardPayload);
            messagingTemplate.convertAndSendToUser(userKey, WsDestinations.USER_QUEUE_EVENTS, dashboardEvent);

            // 4）HEATMAP_FULL（默认 365 天，经 clamp 限制）
            int days = clampHeatmapDays(DEFAULT_HEATMAP_DAYS);
            List<HeatmapPointResp> points = statsService.getHeatmap(userId, days);
            Map<String, Object> heatmapPayload = new LinkedHashMap<>();
            heatmapPayload.put("days", days);
            heatmapPayload.put("points", points);
            heatmapPayload.put("ts", now);
            WsEnvelope<Map<String, Object>> heatmapEvent = WsEnvelope.event(WsEventType.HEATMAP_FULL.name(), requestId,
                    now, heatmapPayload);
            messagingTemplate.convertAndSendToUser(userKey, WsDestinations.USER_QUEUE_EVENTS, heatmapEvent);
        });
    }

    private int clampHeatmapDays(int days) {
        if (days < MIN_HEATMAP_DAYS) {
            return MIN_HEATMAP_DAYS;
        }
        if (days > MAX_HEATMAP_DAYS) {
            return MAX_HEATMAP_DAYS;
        }
        return days;
    }
}
