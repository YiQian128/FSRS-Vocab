package com.zkx.fsrsvocab.modules.study.service.core;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.zkx.fsrsvocab.common.api.ErrorCode;
import com.zkx.fsrsvocab.common.constants.Defaults;
import com.zkx.fsrsvocab.common.exception.BizException;
import com.zkx.fsrsvocab.modules.auth.entity.UserSettings;
import com.zkx.fsrsvocab.modules.auth.service.UserSettingsService;
import com.zkx.fsrsvocab.modules.study.dto.StudyGradeResp;
import com.zkx.fsrsvocab.modules.study.dto.StudyNextResp;
import com.zkx.fsrsvocab.modules.study.dto.StudyGroupResp;
import com.zkx.fsrsvocab.modules.study.entity.ReviewLog;
import com.zkx.fsrsvocab.modules.study.entity.StudyGroup;
import com.zkx.fsrsvocab.modules.study.entity.StudyGroupItem;
import com.zkx.fsrsvocab.modules.study.enums.StudyGroupItemStatus;
import com.zkx.fsrsvocab.modules.study.enums.StudyGroupStatus;
import com.zkx.fsrsvocab.modules.study.enums.StudyGroupType;
import com.zkx.fsrsvocab.modules.study.fsrs.FsrsEngine;
import com.zkx.fsrsvocab.modules.study.mapper.ReviewLogMapper;
import com.zkx.fsrsvocab.modules.study.mapper.StudyGroupItemMapper;
import com.zkx.fsrsvocab.modules.study.mapper.StudyGroupMapper;
import com.zkx.fsrsvocab.modules.study.mapper.UserDailyStatsMapper;
import com.zkx.fsrsvocab.modules.study.service.selector.StudyNextSelector;
import com.zkx.fsrsvocab.modules.study.util.StudyTime;
import com.zkx.fsrsvocab.modules.words.entity.UserWordState;
import com.zkx.fsrsvocab.modules.words.enums.UserWordStatus;
import com.zkx.fsrsvocab.modules.words.mapper.UserWordStateMapper;
import io.github.openspacedrepetition.Card;
import io.github.openspacedrepetition.CardAndReviewLog;
import io.github.openspacedrepetition.State;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;

/**
 * 学习进度服务
 * <p>
 * 负责学习评分提交和进度推进的核心业务逻辑,是整个学习系统的关键组件。
 * <p>
 * 核心功能:
 * <ul>
 * <li>幂等性保证: 基于(user_id, request_id)实现幂等,相同请求返回相同响应</li>
 * <li>并发控制: 使用FOR UPDATE行锁保证同一用户的评分提交串行执行</li>
 * <li>状态更新: 更新单词学习状态(NEW/LEARNING/RELEARNING/REVIEW)和FSRS参数</li>
 * <li>批次管理: 维护学习批次的完成进度和状态</li>
 * <li>数据记录: 写入复习日志和每日统计数据</li>
 * </ul>
 * <p>
 * 时间处理:
 * <ul>
 * <li>存储和比较: 统一使用UTC时间</li>
 * <li>FSRS计算: 使用Instant(UTC)</li>
 * <li>展示: 根据用户时区转换为本地时间</li>
 * </ul>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class StudyProgressService {

    private final StudyGroupMapper groupMapper;
    private final StudyGroupItemMapper itemMapper;
    private final UserWordStateMapper userWordStateMapper;
    private final UserDailyStatsMapper dailyStatsMapper;
    private final ReviewLogMapper reviewLogMapper;
    private final UserSettingsService userSettingsService;
    private final FsrsEngine fsrsEngine;
    private final StudyNextSelector nextSelector;
    private final StudyGroupService groupService;
    private final ObjectMapper objectMapper;

    /**
     * 提交学习评分
     * <p>
     * 这是学习系统的核心方法,处理用户对单词的评分并更新所有相关状态。
     * <p>
     * 执行流程:
     * <ol>
     * <li>参数校验: 验证requestId和rating的有效性</li>
     * <li>幂等检查: 检查是否已处理过相同的requestId</li>
     * <li>并发控制: 锁定学习批次,防止并发冲突</li>
     * <li>顺序校验: 验证提交的单词是否为当前应学习的单词</li>
     * <li>FSRS计算: 使用FSRS算法计算下次复习时间和记忆参数</li>
     * <li>状态更新: 更新单词状态、批次进度、每日统计</li>
     * <li>日志记录: 写入复习日志,支持幂等重放</li>
     * </ol>
     * <p>
     * 幂等性保证:
     * <ul>
     * <li>使用review_log表的(user_id, request_id)唯一约束</li>
     * <li>相同requestId的重复请求返回相同的响应</li>
     * <li>支持响应JSON的自动修复和重建</li>
     * </ul>
     *
     * @param userId           用户ID
     * @param requestId        请求ID,用于幂等性控制
     * @param wordId           单词ID
     * @param rating           评分(1=Again, 2=Hard, 3=Good, 4=Easy)
     * @param reviewDurationMs 复习耗时(毫秒),可选
     * @return 评分结果,包含更新后的状态和下次复习时间
     * @throws BizException 当参数无效、没有活跃批次、单词顺序错误等情况时
     */
    @Transactional
    public StudyGradeResp submitGrade(Long userId, String requestId, Long wordId, int rating,
            Integer reviewDurationMs) {

        if (!StringUtils.hasText(requestId)) {
            throw BizException.of(ErrorCode.REQUEST_ID_REQUIRED);
        }
        if (rating < 1 || rating > 4) {
            throw BizException.of(ErrorCode.INVALID_GRADE);
        }

        StudyGradeResp idempotent = loadIdempotentRespIfExists(userId, requestId);
        if (idempotent != null) {
            return idempotent;
        }

        // 并发保护：按单词定位进行中批次并加锁（学新词/复习可并存，同一组内串行）
        StudyGroup group = groupService.requireActiveGroupContainingWordForUpdate(userId, wordId);
        LocalDateTime now = nowLocal();
        UserSettings settings = requireSettings(userId);
        int learnAheadMinutes = resolveLearnAheadMinutes(settings);
        ZoneId userZone = StudyTime.parseUserZoneOrDefault(settings.getTimezoneId());

        // 幂等加固：并发同 requestId 时，第二个请求会在 group 行锁处等待。
        // 第一个请求提交后，response_json 已写入，此处再次检查可直接回放，避免误报 NEXT_ITEM_MISMATCH。
        StudyGradeResp idempotentAfterLock = loadIdempotentRespIfExists(userId, requestId);
        if (idempotentAfterLock != null) {
            return idempotentAfterLock;
        }

        Long expectedWordId = nextSelector.selectNextWordIdForGuard(userId, group, now, learnAheadMinutes);
        if (expectedWordId == null) {
            StudyNextResp next = nextSelector.selectNext(userId, group, now, learnAheadMinutes);
            LocalDateTime cutoff = now.plusMinutes(learnAheadMinutes);
            LocalDateTime nextDueAtView = StudyTime.toUserLocalFromUtcLdt(next.getNextDueAt(), userZone);
            LocalDateTime cutoffView = StudyTime.toUserLocalFromUtcLdt(cutoff, userZone);
            String msg = String.format(
                    "Not due yet. nextDueAt=%s, learnAheadCutoff=%s",
                    nextDueAtView,
                    cutoffView);
            throw BizException.of(ErrorCode.NOT_DUE_YET, msg);
        }
        if (!wordId.equals(expectedWordId)) {
            String msg = String.format(
                    "Next item mismatch. expectedWordId=%d, actualWordId=%d",
                    expectedWordId,
                    wordId);
            throw BizException.of(ErrorCode.STUDY_NEXT_ITEM_MISMATCH, msg);
        }

        StudyGroupItem item = groupService.requirePendingItemForUpdate(group.getId(), wordId);

        ReviewLog reviewLog = new ReviewLog();
        reviewLog.setUserId(userId);
        reviewLog.setGroupId(group.getId());
        reviewLog.setWordId(wordId);
        reviewLog.setRequestId(requestId);
        reviewLog.setRating(rating);
        reviewLog.setReviewedAt(now);
        reviewLog.setCreatedAt(now);
        reviewLog.setUpdatedAt(now);
        try {
            reviewLogMapper.insert(reviewLog);
        } catch (DuplicateKeyException dup) {
            // review_log 仅对 (user_id, request_id) 做唯一约束；DuplicateKey 只应被视为“相同 requestId
            // 的幂等重放/处理中”。
            StudyGradeResp resp = loadIdempotentRespIfExists(userId, requestId);
            if (resp != null) {
                return resp;
            }
            throw BizException.of(ErrorCode.REQUEST_IN_PROGRESS);
        }

        UserWordState prevState = userWordStateMapper.selectForUpdate(userId, wordId);

        String prevStatus = prevState == null ? UserWordStatus.NEW.name() : prevState.getStatus();

        Card nextCard;
        String reviewLogJson = null;
        if (settings.getFsrsEnabled() == null || settings.getFsrsEnabled() == 0) {
            nextCard = fallbackSchedule(prevState, now, rating);
        } else {
            Card card = fsrsEngine.restoreCard(prevState == null ? null : prevState.getFsrsState());
            CardAndReviewLog carl = fsrsEngine.review(settings, card, rating, StudyTime.instantFromUtcLdt(now),
                    reviewDurationMs);
            nextCard = carl.card();
            if (carl.reviewLog() != null) {
                reviewLogJson = carl.reviewLog().toJson();
            }
        }

        String nextStatus = mapCardStateToUserStatus(nextCard.getState());
        LocalDateTime dueAt = StudyTime.utcLdtFromInstant(nextCard.getDue());

        boolean completed = UserWordStatus.REVIEW.name().equals(nextStatus);

        upsertUserWordState(userId, wordId, prevState, nextCard, nextStatus, dueAt, rating, now);

        item.setGrade(rating);
        item.setReviewedAt(now);
        item.setUpdatedAt(now);
        if (completed) {
            item.setItemStatus(StudyGroupItemStatus.DONE.name());
        }
        itemMapper.updateById(item);

        // doneCount 仅统计本组内已「毕业」的单词数（进入 REVIEW 状态），用于前端 0/20 计数
        int doneCount = group.getDoneCount() == null ? 0 : group.getDoneCount();
        if (completed) {
            doneCount++;
            group.setDoneCount(doneCount);
        }
        // 仅当「已毕业数≥总数」、「没有下一题可出」且「组内无 PENDING 条目」时才结束组；否则「重来」的词会在本组内再次出现
        if (doneCount >= group.getTotalCount()) {
            StudyNextResp nextAfter = nextSelector.selectNext(userId, group, now, learnAheadMinutes);
            int pendingInGroup = itemMapper.countPendingByGroupId(group.getId());
            if ((nextAfter == null || nextAfter.getNextItem() == null) && pendingInGroup == 0) {
                group.setStatus(StudyGroupStatus.FINISHED.name());
                group.setFinishedAt(now);
                group.setUpdatedAt(now);
                groupMapper.updateCompletion(group.getId(), doneCount, group.getStatus(), group.getFinishedAt(), group.getUpdatedAt());
            }
        }
        if (group.getUpdatedAt() == null) {
            group.setUpdatedAt(now);
        }
        groupMapper.updateById(group);

        // S1-1：daily stats 的 stat_date 使用“用户时区 + dayStartHour(默认4点)换日”的 businessDate
        Instant nowI = StudyTime.instantFromUtcLdt(now);
        int dayStartHour = StudyTime.normalizeDayStartHour(settings.getDayStartHour());
        LocalDate statDate = StudyTime.businessDate(nowI, userZone, dayStartHour);
        upsertDailyStats(userId, group.getGroupType(), statDate, rating, completed);

        StudyGroupResp groupResp = StudyGroupStatus.IN_PROGRESS.name().equals(group.getStatus())
                ? groupService.buildGroupResp(userId, group)
                : null;

        LocalDateTime dueAtView = StudyTime.toUserLocalFromUtcLdt(dueAt, userZone);
        StudyGradeResp resp = new StudyGradeResp(wordId, rating, prevStatus, nextStatus, dueAtView, groupResp);

        try {
            reviewLog.setPrevStatus(prevStatus);
            reviewLog.setNextStatus(nextStatus);
            reviewLog.setCardJson(nextCard.toJson());
            reviewLog.setDueAtUtc(dueAt);
            reviewLog.setReviewLogJson(reviewLogJson);
            reviewLog.setResponseJson(objectMapper.writeValueAsString(resp));
            reviewLog.setUpdatedAt(now);
            reviewLogMapper.updateById(reviewLog);
        } catch (Exception e) {
            log.error("submitGrade failed: userId={}, wordId={}", userId, wordId, e);
            throw BizException.of(ErrorCode.SYSTEM_ERROR);
        }

        return resp;
    }

    private LocalDateTime nowLocal() {
        // S1-1：内部存储/比较统一使用 UTC。
        return StudyTime.nowUtc();
    }

    private int resolveLearnAheadMinutes(UserSettings settings) {
        Integer v = settings == null ? null : settings.getLearnAheadMinutes();
        if (v == null)
            return Defaults.DEFAULT_LEARN_AHEAD_MINUTES;
        if (v < 0)
            return 0;
        if (v > Defaults.MAX_LEARN_AHEAD_MINUTES)
            return Defaults.MAX_LEARN_AHEAD_MINUTES;
        return v;
    }

    private UserSettings requireSettings(Long userId) {

        return userSettingsService.getOrCreateEntity(userId);
    }

    private String mapCardStateToUserStatus(State state) {
        if (state == null) {
            return UserWordStatus.LEARNING.name();
        }
        return switch (state) {
            case REVIEW -> UserWordStatus.REVIEW.name();
            case RELEARNING -> UserWordStatus.RELEARNING.name();
            case LEARNING -> UserWordStatus.LEARNING.name();
            default -> UserWordStatus.LEARNING.name();
        };
    }

    /**
     * FSRS关闭时的降级调度策略
     * <p>
     * 当用户未启用FSRS算法时,使用简化的固定间隔调度:
     * <ul>
     * <li>Again(1分): 10分钟后复习</li>
     * <li>Hard(2分): 30分钟后复习</li>
     * <li>Good(3分): 1天后复习</li>
     * <li>Easy(4分): 3天后复习</li>
     * </ul>
     * <p>
     * 状态转换规则:
     * <ul>
     * <li>评分>=3: 进入REVIEW状态(已掌握)</li>
     * <li>评分<3且来自复习队列: 进入RELEARNING状态(重新学习)</li>
     * <li>评分<3且来自新词队列: 保持LEARNING状态(学习中)</li>
     * </ul>
     *
     * @param prevState 之前的单词状态
     * @param now       当前时间
     * @param rating    用户评分
     * @return 更新后的Card对象
     */
    private Card fallbackSchedule(UserWordState prevState, LocalDateTime now, int rating) {
        Card card = fsrsEngine.restoreCard(prevState == null ? null : prevState.getFsrsState());

        // 以 user_word_state.status 为准判断是否来自 Review 队列（避免 fsrs_state 为空/漂移时误判）
        String prevStatus = prevState == null ? null : prevState.getStatus();
        boolean fromReviewQueue = UserWordStatus.REVIEW.name().equals(prevStatus)
                || UserWordStatus.RELEARNING.name().equals(prevStatus);

        java.time.Instant reviewAt = StudyTime.instantFromUtcLdt(now);
        java.time.Duration next;
        switch (rating) {
            case 1 -> next = java.time.Duration.ofMinutes(10);
            case 2 -> next = java.time.Duration.ofMinutes(30);
            case 4 -> next = java.time.Duration.ofDays(3);
            case 3 -> next = java.time.Duration.ofDays(1);
            default -> next = java.time.Duration.ofDays(1);
        }
        card.setLastReview(reviewAt);
        card.setDue(reviewAt.plus(next));
        if (rating >= 3) {
            card.setState(State.REVIEW);
            card.setStep(null);
        } else {
            card.setState(fromReviewQueue ? State.RELEARNING : State.LEARNING);
            if (card.getStep() == null) {
                card.setStep(0);
            }
        }
        return card;
    }

    private void upsertUserWordState(
            Long userId,
            Long wordId,
            UserWordState existing,
            Card nextCard,
            String nextStatus,
            LocalDateTime dueAt,
            int rating,
            LocalDateTime now) {
        if (existing == null) {
            UserWordState row = new UserWordState();
            row.setUserId(userId);
            row.setWordId(wordId);
            row.setStatus(nextStatus);
            row.setFsrsState(nextCard.toJson());
            row.setDueAt(dueAt);
            row.setLearnedAt(UserWordStatus.REVIEW.name().equals(nextStatus) ? now : null);
            row.setLastGrade(rating);
            row.setLastReviewedAt(now);
            row.setCreatedAt(now);
            row.setUpdatedAt(now);
            userWordStateMapper.insert(row);
            return;
        }

        existing.setStatus(nextStatus);
        existing.setFsrsState(nextCard.toJson());
        existing.setDueAt(dueAt);
        if (existing.getLearnedAt() == null && UserWordStatus.REVIEW.name().equals(nextStatus)) {
            existing.setLearnedAt(now);
        }
        existing.setLastGrade(rating);
        existing.setLastReviewedAt(now);
        existing.setUpdatedAt(now);
        userWordStateMapper.updateById(existing);
    }

    private void upsertDailyStats(Long userId, String groupType, LocalDate statDate, int rating, boolean completed) {
        boolean isNewGroup = StudyGroupType.NEW.name().equals(groupType);
        boolean isReviewGroup = StudyGroupType.REVIEW.name().equals(groupType);

        int newDoneInc = (completed && isNewGroup) ? 1 : 0;
        int reviewDoneInc = (completed && isReviewGroup) ? 1 : 0;

        int againInc = (rating == 1) ? 1 : 0;
        int hardInc = (rating == 2) ? 1 : 0;
        int goodInc = (rating == 3) ? 1 : 0;
        int easyInc = (rating == 4) ? 1 : 0;

        dailyStatsMapper.upsertDailyStatsIncrement(
                userId,
                statDate,
                newDoneInc,
                reviewDoneInc,
                againInc,
                hardInc,
                goodInc,
                easyInc);
    }

    private StudyGradeResp loadIdempotentRespIfExists(Long userId, String requestId) {
        ReviewLog existed = reviewLogMapper.selectOne(new LambdaQueryWrapper<ReviewLog>()
                .eq(ReviewLog::getUserId, userId)
                .eq(ReviewLog::getRequestId, requestId)
                .last("LIMIT 1"));
        if (existed == null) {
            return null;
        }
        if (!StringUtils.hasText(existed.getResponseJson())) {
            throw BizException.of(ErrorCode.REQUEST_IN_PROGRESS);
        }

        // 正常路径：可反序列化则直接回放。
        try {
            StudyGradeResp parsed = objectMapper.readValue(existed.getResponseJson(), StudyGradeResp.class);
            if (isUsableIdempotentResp(parsed)) {
                return parsed;
            }
        } catch (Exception ignore) {
        }
        // S3：response_json 结构演进导致反序列化失败，或虽可解析但缺少核心字段时，
        // 必须降级/自愈，禁止把半残响应直接回放给客户端。
        StudyGradeResp rebuilt = rebuildIdempotentRespFromReviewLog(userId, existed);
        if (rebuilt == null) {
            // 兜底：至少返回核心字段，避免客户端被系统错误卡死。
            return new StudyGradeResp(
                    existed.getWordId(),
                    existed.getRating(),
                    existed.getPrevStatus(),
                    existed.getNextStatus(),
                    null,
                    null);
        }
        // 自愈：用“当前版本结构”的 response_json 覆盖写回，避免下次再失败。
        try {
            String fixedJson = objectMapper.writeValueAsString(rebuilt);
            reviewLogMapper.updateResponseJsonAndUpdatedAt(existed.getId(), fixedJson, nowLocal());
        } catch (Exception ignore2) {
            // ignore
        }
        return rebuilt;
    }

    private boolean isUsableIdempotentResp(StudyGradeResp resp) {
        return resp != null
                && resp.getWordId() != null
                && resp.getRating() != null
                && StringUtils.hasText(resp.getPrevStatus())
                && StringUtils.hasText(resp.getNextStatus());
    }

    /**
     * 重建幂等响应
     * <p>
     * 当review_log中的response_json反序列化失败时(可能由于数据结构演进),
     * 尝试从review_log的其他字段重建StudyGradeResp对象。
     * <p>
     * 重建策略:
     * <ol>
     * <li>优先使用review_log.due_at_utc字段(最可靠)</li>
     * <li>其次尝试从card_json中解析due字段</li>
     * <li>最后从user_word_state.due_at获取(可能已被后续评分更新)</li>
     * </ol>
     * <p>
     * 注意: 重建的响应可能与历史不完全一致,但保证核心字段可用
     *
     * @param userId 用户ID
     * @param log    复习日志记录
     * @return 重建的响应对象,失败时返回null
     */
    private StudyGradeResp rebuildIdempotentRespFromReviewLog(Long userId, ReviewLog log) {
        if (log == null) {
            return null;
        }

        UserSettings settings = requireSettings(userId);
        ZoneId userZone = StudyTime.parseUserZoneOrDefault(settings.getTimezoneId());
        // 1) dueAt：优先使用 review_log.due_at_utc（最稳定、与历史一致）。
        LocalDateTime dueAtUtc = log.getDueAtUtc();

        // 2) 其次：从 cardJson 容错提取 due（避免依赖 Card.fromJson 的完整可解析性）。
        if (dueAtUtc == null && StringUtils.hasText(log.getCardJson())) {
            Instant dueI = tryParseDueInstantFromCardJson(log.getCardJson());
            if (dueI != null) {
                dueAtUtc = StudyTime.utcLdtFromInstant(dueI);
            }
        }

        // 3) 最后兜底：回退到当前 user_word_state.due_at。
        // 注意：这是“无法保证历史一致”的最后兜底路径（卡片可能已被后续评分推进，due_at 已变化）。
        if (dueAtUtc == null) {
            UserWordState state = userWordStateMapper.selectOne(new LambdaQueryWrapper<UserWordState>()
                    .eq(UserWordState::getUserId, userId)
                    .eq(UserWordState::getWordId, log.getWordId())
                    .last("LIMIT 1"));
            if (state != null) {
                dueAtUtc = state.getDueAt();
            }
        }

        LocalDateTime dueAtView = dueAtUtc == null ? null : StudyTime.toUserLocalFromUtcLdt(dueAtUtc, userZone);

        // 3) groupResp：仅当 group 仍进行中时尝试重建。
        StudyGroupResp groupResp = null;
        if (log.getGroupId() != null) {
            try {
                StudyGroup group = groupMapper.selectById(log.getGroupId());
                if (group != null
                        && userId.equals(group.getUserId())
                        && StudyGroupStatus.IN_PROGRESS.name().equals(group.getStatus())) {
                    groupResp = groupService.buildGroupResp(userId, group);
                }
            } catch (Exception ignore) {
                groupResp = null;
            }
        }

        return new StudyGradeResp(
                log.getWordId(),
                log.getRating(),
                log.getPrevStatus(),
                log.getNextStatus(),
                dueAtView,
                groupResp);
    }

    /**
     * 从Card JSON中提取due时间
     * <p>
     * 容错解析策略,尽最大努力从FSRS Card的JSON中提取due字段:
     * <ol>
     * <li>优先使用Card.fromJson官方反序列化</li>
     * <li>失败时使用Jackson直接解析due字段</li>
     * <li>支持ISO-8601字符串和epoch时间戳(秒/毫秒)</li>
     * </ol>
     *
     * @param cardJson Card对象的JSON字符串
     * @return due时间的Instant对象,解析失败时返回null
     */
    private Instant tryParseDueInstantFromCardJson(String cardJson) {
        if (!StringUtils.hasText(cardJson)) {
            return null;
        }
        // 1) 优先：官方 Card JSON 反序列化（可能因结构演进失败）
        try {
            Card card = Card.fromJson(cardJson);
            if (card != null && card.getDue() != null) {
                return card.getDue();
            }
        } catch (Exception ignore) {
            // ignore
        }

        // 2) 兜底：只解析 due 字段（避免依赖完整 Card 结构）
        try {
            JsonNode root = objectMapper.readTree(cardJson);
            if (root == null)
                return null;
            JsonNode dueNode = root.get("due");
            if (dueNode == null || dueNode.isNull())
                return null;
            if (dueNode.isTextual()) {
                return Instant.parse(dueNode.asText());
            }
            if (dueNode.isNumber()) {
                long v = dueNode.asLong();
                // heuristic: >= 1e12 -> epoch millis, else epoch seconds
                return v >= 1_000_000_000_000L ? Instant.ofEpochMilli(v) : Instant.ofEpochSecond(v);
            }
            return null;
        } catch (Exception ignore) {
            return null;
        }
    }

}
