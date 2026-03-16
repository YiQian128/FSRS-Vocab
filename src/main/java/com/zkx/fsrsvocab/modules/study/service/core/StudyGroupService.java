package com.zkx.fsrsvocab.modules.study.service.core;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.zkx.fsrsvocab.common.api.ErrorCode;
import com.zkx.fsrsvocab.common.constants.Defaults;
import com.zkx.fsrsvocab.common.exception.BizException;
import com.zkx.fsrsvocab.modules.auth.entity.UserSettings;
import com.zkx.fsrsvocab.modules.auth.service.UserSettingsService;
import com.zkx.fsrsvocab.modules.study.dto.StudyGroupItemResp;
import com.zkx.fsrsvocab.modules.study.dto.StudyGroupResp;
import com.zkx.fsrsvocab.modules.study.dto.StudyNextResp;
import com.zkx.fsrsvocab.modules.study.entity.StudyGroup;
import com.zkx.fsrsvocab.modules.study.entity.StudyGroupItem;
import com.zkx.fsrsvocab.modules.study.enums.StudyGroupItemStatus;
import com.zkx.fsrsvocab.modules.study.enums.StudyGroupStatus;
import com.zkx.fsrsvocab.modules.study.enums.StudyGroupType;
import com.zkx.fsrsvocab.modules.study.fsrs.FsrsEngine;
import com.zkx.fsrsvocab.modules.study.mapper.StudyGroupItemMapper;
import com.zkx.fsrsvocab.modules.study.mapper.StudyGroupMapper;
import com.zkx.fsrsvocab.modules.study.mapper.StudyQueryMapper;
import com.zkx.fsrsvocab.modules.study.mapper.row.ReviewCandidateRow;
import com.zkx.fsrsvocab.modules.study.mapper.row.StudyGroupItemWordRow;
import com.zkx.fsrsvocab.modules.study.service.selector.StudyNextSelector;
import com.zkx.fsrsvocab.modules.study.util.StudyTime;
import com.zkx.fsrsvocab.modules.wordbook.entity.Wordbook;
import com.zkx.fsrsvocab.modules.wordbook.mapper.WordbookMapper;
import com.zkx.fsrsvocab.modules.words.enums.UserWordStatus;
import com.zkx.fsrsvocab.modules.words.mapper.UserWordStateMapper;
import io.github.openspacedrepetition.Card;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 学习批次服务
 * <p>
 * 负责学习批次(study_group)和批次条目(study_group_item)的创建、查询和状态管理。
 * <p>
 * 核心业务逻辑:
 * <ul>
 * <li>NEW批次: 从当前词书中选取未学习的单词,创建新词学习批次</li>
 * <li>REVIEW批次: 选取到期需要复习的单词,创建复习批次</li>
 * <li>批次唯一性: 同一用户同时只能有一个进行中的批次</li>
 * <li>FSRS优先级: 启用FSRS时,按可提取性排序选择复习单词</li>
 * </ul>
 * <p>
 * 时间处理策略:
 * <ul>
 * <li>存储和比较: 统一使用UTC时间</li>
 * <li>展示: 根据用户时区设置转换为本地时间</li>
 * </ul>
 */
@Service("studyGroupCoreService")
@RequiredArgsConstructor
public class StudyGroupService {

    private final StudyGroupMapper groupMapper;
    private final StudyGroupItemMapper itemMapper;
    private final StudyQueryMapper queryMapper;
    private final UserSettingsService userSettingsService;
    private final WordbookMapper wordbookMapper;
    private final StudyNextSelector nextSelector;
    private final FsrsEngine fsrsEngine;
    private final UserWordStateMapper userWordStateMapper;

    /**
     * 获取当前活跃的学习批次（按类型）
     * <p>
     * 若指定 groupType，则返回该类型的进行中批次；否则返回任意一个进行中批次（兼容旧调用）。
     *
     * @param userId    用户ID
     * @param groupType 批次类型 NEW/REVIEW，可为 null
     * @return 学习批次响应，无则返回 null
     */
    public StudyGroupResp getCurrentGroup(Long userId, String groupType) {
        StudyGroup active = groupType != null && !groupType.isEmpty()
                ? findActiveGroupByType(userId, groupType)
                : findActiveGroup(userId);
        if (active == null) {
            return null;
        }
        return buildGroupResp(userId, active);
    }

    /**
     * 获取当前活跃的学习批次（不区分类型，兼容旧逻辑）
     */
    public StudyGroupResp getCurrentGroup(Long userId) {
        return getCurrentGroup(userId, null);
    }

    /**
     * 开始新词学习批次
     * <p>
     * 创建一个新的学习批次,从当前词书中选取未学习的单词。
     * 如果已有活跃批次,则返回现有批次。
     * <p>
     * 业务规则:
     * <ul>
     * <li>有到期复习时仍允许开新词组（与复习组互不干扰）；是否先复习由前端提醒，不在此处拦截</li>
     * <li>批次大小由用户设置的 group_size 控制，实际数量为 min(group_size, 可选新词数)</li>
     * <li>自动为新单词创建user_word_state记录</li>
     * </ul>
     *
     * @param userId 用户ID
     * @return 新创建的学习批次信息
     * @throws BizException 当没有新词可学时
     */
    @Transactional
    public StudyGroupResp startNewGroup(Long userId) {
        StudyGroup active = findActiveGroupByType(userId, StudyGroupType.NEW.name());
        if (active != null) {
            return buildGroupResp(userId, active);
        }

        UserSettings settings = requireSettings(userId);
        Long wordbookId = requireCurrentWordbookId(settings);
        requireWordbookExists(wordbookId);

        LocalDateTime now = nowLocal();
        int groupSize = resolveGroupSize(settings);
        List<Long> wordIds = queryMapper.selectNewWordIds(userId, wordbookId, groupSize);
        if (wordIds == null || wordIds.isEmpty()) {
            throw BizException.of(ErrorCode.STUDY_NO_NEW_WORDS);
        }

        userWordStateMapper.insertIgnoreNewStates(userId, wordIds);

        StudyGroup group = new StudyGroup();
        group.setUserId(userId);
        group.setWordbookId(wordbookId);
        group.setGroupType(StudyGroupType.NEW.name());
        group.setStatus(StudyGroupStatus.IN_PROGRESS.name());
        group.setGroupSize(wordIds.size());
        group.setTotalCount(wordIds.size());
        group.setDoneCount(0);
        group.setStartedAt(now);
        group.setCreatedAt(now);
        group.setUpdatedAt(now);
        try {
            groupMapper.insert(group);
        } catch (DuplicateKeyException dup) {
            StudyGroup existed = findActiveGroupByType(userId, StudyGroupType.NEW.name());
            if (existed != null) {
                return buildGroupResp(userId, existed);
            }
            throw dup;
        }

        batchInsertGroupItems(userId, group.getId(), wordIds, now);
        return buildGroupResp(userId, groupMapper.selectById(group.getId()));
    }

    /**
     * 开始复习批次
     * <p>
     * 创建一个复习批次,选取到期需要复习的单词。
     * 如果已有活跃批次,则返回现有批次。
     * <p>
     * 选词策略:
     * <ul>
     * <li>启用FSRS: 按可提取性(retrievability)排序,优先复习遗忘风险高的单词</li>
     * <li>未启用FSRS: 按due_at时间排序,优先复习到期时间早的单词</li>
     * </ul>
     *
     * @param userId 用户ID
     * @return 新创建的复习批次信息
     * @throws BizException 当没有到期复习时
     */
    @Transactional
    public StudyGroupResp startReviewGroup(Long userId) {
        StudyGroup active = findActiveGroupByType(userId, StudyGroupType.REVIEW.name());
        if (active != null) {
            return buildGroupResp(userId, active);
        }

        UserSettings settings = requireSettings(userId);
        Long wordbookId = requireCurrentWordbookId(settings);
        requireWordbookExists(wordbookId);

        LocalDateTime now = nowLocal();
        int groupSize = resolveGroupSize(settings);
        List<Long> dueWordIds;
        if (isFsrsEnabled(settings)) {
            int candidateLimit = resolveReviewCandidateLimit(groupSize);
            List<ReviewCandidateRow> candidates = queryMapper.selectDueReviewCandidates(
                    userId,
                    wordbookId,
                    UserWordStatus.REVIEW.name(),
                    now,
                    candidateLimit);

            candidates.sort(
                    Comparator.comparingDouble((ReviewCandidateRow r) -> safeReviewRetrievability(settings, r))
                            .thenComparing(ReviewCandidateRow::getDueAt,
                                    Comparator.nullsLast(Comparator.naturalOrder()))
                            .thenComparing(ReviewCandidateRow::getWordId,
                                    Comparator.nullsLast(Comparator.naturalOrder())));

            dueWordIds = candidates.stream()
                    .limit(groupSize)
                    .map(ReviewCandidateRow::getWordId)
                    .collect(Collectors.toList());
        } else {
            dueWordIds = queryMapper.selectDueReviewWordIds(
                    userId,
                    wordbookId,
                    UserWordStatus.REVIEW.name(),
                    now,
                    groupSize);
        }
        if (dueWordIds == null || dueWordIds.isEmpty()) {
            throw BizException.of(ErrorCode.STUDY_NO_DUE_REVIEW);
        }

        StudyGroup group = new StudyGroup();
        group.setUserId(userId);
        group.setWordbookId(wordbookId);
        group.setGroupType(StudyGroupType.REVIEW.name());
        group.setStatus(StudyGroupStatus.IN_PROGRESS.name());
        group.setGroupSize(dueWordIds.size());
        group.setTotalCount(dueWordIds.size());
        group.setDoneCount(0);
        group.setStartedAt(now);
        group.setCreatedAt(now);
        group.setUpdatedAt(now);
        try {
            groupMapper.insert(group);
        } catch (DuplicateKeyException dup) {
            StudyGroup existed = findActiveGroupByType(userId, StudyGroupType.REVIEW.name());
            if (existed != null) {
                return buildGroupResp(userId, existed);
            }
            throw dup;
        }

        batchInsertGroupItems(userId, group.getId(), dueWordIds, now);
        return buildGroupResp(userId, groupMapper.selectById(group.getId()));
    }

    /**
     * 获取批次中的下一个待学习单词
     * <p>
     * 根据学习策略选择下一个应该学习的单词:
     * <ul>
     * <li>优先返回PENDING状态的单词</li>
     * <li>考虑learn_ahead_minutes设置,可能提前返回未到期的复习单词</li>
     * <li>如果批次已完成,返回完成状态</li>
     * </ul>
     *
     * @param userId  用户ID
     * @param groupId 学习批次ID
     * @return 下一个单词信息,包含单词详情和到期时间
     */
    public StudyNextResp getNext(Long userId, Long groupId) {
        StudyGroup group = groupMapper.selectById(groupId);
        if (group == null || !userId.equals(group.getUserId())) {
            throw BizException.of(ErrorCode.STUDY_GROUP_NOT_FOUND);
        }
        if (!StudyGroupStatus.IN_PROGRESS.name().equals(group.getStatus())) {
            return new StudyNextResp(
                    group.getId(),
                    group.getGroupType(),
                    group.getStatus(),
                    group.getTotalCount(),
                    group.getDoneCount(),
                    null,
                    null);
        }
        UserSettings settings = requireSettings(userId);
        int learnAheadMinutes = resolveLearnAheadMinutes(settings);
        ZoneId userZone = StudyTime.parseUserZoneOrDefault(settings.getTimezoneId());

        StudyNextResp next = nextSelector.selectNext(userId, group, nowLocal(), learnAheadMinutes);
        if (next != null) {
            next.setNextDueAt(StudyTime.toUserLocalFromUtcLdt(next.getNextDueAt(), userZone));
        }
        return next == null
                ? new StudyNextResp(group.getId(), group.getGroupType(), group.getStatus(), group.getTotalCount(),
                        group.getDoneCount(), null, null)
                : next;
    }

    /**
     * 查找用户当前活跃的学习批次（不区分类型，取最新一条）
     *
     * @param userId 用户ID
     * @return 活跃的学习批次,如果没有则返回null
     */
    public StudyGroup findActiveGroup(Long userId) {
        return groupMapper.selectOne(new LambdaQueryWrapper<StudyGroup>()
                .eq(StudyGroup::getUserId, userId)
                .eq(StudyGroup::getStatus, StudyGroupStatus.IN_PROGRESS.name())
                .orderByDesc(StudyGroup::getId)
                .last("LIMIT 1"));
    }

    /**
     * 按类型查找用户当前活跃的学习批次（学新词/复习各可有一个进行中）
     *
     * @param userId    用户ID
     * @param groupType NEW 或 REVIEW
     * @return 该类型的进行中批次，无则 null
     */
    public StudyGroup findActiveGroupByType(Long userId, String groupType) {
        if (userId == null || groupType == null || groupType.isEmpty()) {
            return null;
        }
        return groupMapper.selectOne(new LambdaQueryWrapper<StudyGroup>()
                .eq(StudyGroup::getUserId, userId)
                .eq(StudyGroup::getGroupType, groupType)
                .eq(StudyGroup::getStatus, StudyGroupStatus.IN_PROGRESS.name())
                .orderByDesc(StudyGroup::getId)
                .last("LIMIT 1"));
    }

    /**
     * 查找包含指定单词的进行中批次（用于评分时定位组）
     *
     * @param userId 用户ID
     * @param wordId 单词ID
     * @return 包含该单词且状态为 IN_PROGRESS 的批次，无则 null
     */
    public StudyGroup findActiveGroupContainingWord(Long userId, Long wordId) {
        if (userId == null || wordId == null) {
            return null;
        }
        Long groupId = queryMapper.selectActiveGroupIdContainingWord(userId, wordId);
        if (groupId == null) {
            return null;
        }
        StudyGroup g = groupMapper.selectById(groupId);
        if (g == null || !userId.equals(g.getUserId())
                || !StudyGroupStatus.IN_PROGRESS.name().equals(g.getStatus())) {
            return null;
        }
        return g;
    }

    /**
     * 获取用户当前活跃的学习批次(必须存在)
     *
     * @param userId 用户ID
     * @return 活跃的学习批次
     * @throws BizException 当没有活跃批次时
     */
    public StudyGroup requireActiveGroup(Long userId) {
        StudyGroup active = findActiveGroup(userId);
        if (active == null) {
            throw BizException.of(ErrorCode.STUDY_NO_ACTIVE_GROUP);
        }
        return active;
    }

    /**
     * 获取并锁定用户当前活跃的学习批次（不区分类型，取最新一条）
     * <p>
     * 必须在事务内调用。
     */
    public StudyGroup requireActiveGroupForUpdate(Long userId) {
        StudyGroup active = groupMapper.selectOne(new LambdaQueryWrapper<StudyGroup>()
                .eq(StudyGroup::getUserId, userId)
                .eq(StudyGroup::getStatus, StudyGroupStatus.IN_PROGRESS.name())
                .orderByDesc(StudyGroup::getId)
                .last("LIMIT 1 FOR UPDATE"));
        if (active == null) {
            throw BizException.of(ErrorCode.STUDY_NO_ACTIVE_GROUP);
        }
        return active;
    }

    /**
     * 按单词定位进行中批次并加锁（学新词/复习可并存时，评分需指定是哪个组）
     *
     * @param userId 用户ID
     * @param wordId 单词ID
     * @return 包含该单词且 IN_PROGRESS 的批次（已加锁）
     * @throws BizException 当不存在这样的批次时
     */
    public StudyGroup requireActiveGroupContainingWordForUpdate(Long userId, Long wordId) {
        StudyGroup group = findActiveGroupContainingWord(userId, wordId);
        if (group == null) {
            throw BizException.of(ErrorCode.STUDY_WORD_NOT_IN_GROUP);
        }
        StudyGroup locked = groupMapper.selectOne(new LambdaQueryWrapper<StudyGroup>()
                .eq(StudyGroup::getId, group.getId())
                .last("LIMIT 1 FOR UPDATE"));
        if (locked == null) {
            throw BizException.of(ErrorCode.STUDY_GROUP_NOT_FOUND);
        }
        return locked;
    }

    /**
     * 获取批次中指定单词的待学习条目
     *
     * @param groupId 批次ID
     * @param wordId  单词ID
     * @return 批次条目
     * @throws BizException 当单词不在批次中或已完成时
     */
    public StudyGroupItem requirePendingItem(Long groupId, Long wordId) {
        StudyGroupItem item = itemMapper.selectOne(new LambdaQueryWrapper<StudyGroupItem>()
                .eq(StudyGroupItem::getGroupId, groupId)
                .eq(StudyGroupItem::getWordId, wordId)
                .last("LIMIT 1"));
        if (item == null) {
            throw BizException.of(ErrorCode.STUDY_WORD_NOT_IN_GROUP);
        }
        if (StudyGroupItemStatus.DONE.name().equals(item.getItemStatus())) {
            throw BizException.of(ErrorCode.STUDY_ITEM_ALREADY_DONE);
        }
        return item;
    }

    /**
     * 获取并锁定批次中指定单词的待学习条目
     * <p>
     * 使用FOR UPDATE行锁,防止并发提交评分时的数据不一致。
     * 必须在事务内调用。
     *
     * @param groupId 批次ID
     * @param wordId  单词ID
     * @return 批次条目(已加锁)
     * @throws BizException 当单词不在批次中或已完成时
     */
    public StudyGroupItem requirePendingItemForUpdate(Long groupId, Long wordId) {
        StudyGroupItem item = itemMapper.selectOne(new LambdaQueryWrapper<StudyGroupItem>()
                .eq(StudyGroupItem::getGroupId, groupId)
                .eq(StudyGroupItem::getWordId, wordId)
                .last("LIMIT 1 FOR UPDATE"));
        if (item == null) {
            throw BizException.of(ErrorCode.STUDY_WORD_NOT_IN_GROUP);
        }
        if (StudyGroupItemStatus.DONE.name().equals(item.getItemStatus())) {
            throw BizException.of(ErrorCode.STUDY_ITEM_ALREADY_DONE);
        }
        return item;
    }

    /**
     * 构建学习批次响应对象
     * <p>
     * 查询批次的所有单词信息,计算下一个待学习单词,并转换时间为用户时区
     *
     * @param userId 用户ID
     * @param group  学习批次实体
     * @return 学习批次响应对象
     */
    public StudyGroupResp buildGroupResp(Long userId, StudyGroup group) {
        List<StudyGroupItemWordRow> rows = queryMapper.selectGroupItemsWithWord(group.getId());
        List<StudyGroupItemResp> items = new ArrayList<>();
        for (StudyGroupItemWordRow r : rows) {
            items.add(toItemResp(r));
        }

        UserSettings settings = requireSettings(userId);
        int learnAheadMinutes = resolveLearnAheadMinutes(settings);
        ZoneId userZone = StudyTime.parseUserZoneOrDefault(settings.getTimezoneId());
        StudyNextResp next = nextSelector.selectNext(userId, group, nowLocal(), learnAheadMinutes);
        return StudyGroupResp.builder()
                .groupId(group.getId())
                .groupType(group.getGroupType())
                .status(group.getStatus())
                .wordbookId(group.getWordbookId())
                .groupSize(group.getGroupSize())
                .totalCount(group.getTotalCount())
                .doneCount(group.getDoneCount())
                .startedAt(StudyTime.toUserLocalFromUtcLdt(group.getStartedAt(), userZone))
                .finishedAt(StudyTime.toUserLocalFromUtcLdt(group.getFinishedAt(), userZone))
                .nextItem(next == null ? null : next.getNextItem())
                .nextDueAt(next == null ? null : StudyTime.toUserLocalFromUtcLdt(next.getNextDueAt(), userZone))
                .items(items)
                .build();
    }

    private LocalDateTime nowLocal() {
        // 内部存储和比较统一使用UTC时间
        return StudyTime.nowUtc();
    }

    private UserSettings requireSettings(Long userId) {

        return userSettingsService.getOrCreateEntity(userId);
    }

    private Long requireCurrentWordbookId(UserSettings settings) {
        Long wordbookId = settings.getCurrentWordbookId();
        if (wordbookId == null) {
            throw BizException.of(ErrorCode.WORDBOOK_NOT_FOUND);
        }
        return wordbookId;
    }

    private void requireWordbookExists(Long wordbookId) {
        Wordbook wb = wordbookMapper.selectById(wordbookId);
        if (wb == null) {
            throw BizException.of(ErrorCode.WORDBOOK_NOT_FOUND);
        }
    }

    private int resolveGroupSize(UserSettings settings) {
        Integer size = settings.getGroupSize();
        if (size == null || size < 1) {
            return Defaults.DEFAULT_GROUP_SIZE;
        }
        return Math.min(size, Defaults.MAX_GROUP_SIZE);
    }

    private int resolveLearnAheadMinutes(UserSettings settings) {
        Integer v = settings != null ? settings.getLearnAheadMinutes() : null;
        if (v == null)
            return Defaults.DEFAULT_LEARN_AHEAD_MINUTES;
        if (v < 0)
            return 0;
        if (v > Defaults.MAX_LEARN_AHEAD_MINUTES)
            return Defaults.MAX_LEARN_AHEAD_MINUTES;
        return v;
    }

    private boolean isFsrsEnabled(UserSettings settings) {
        Integer enabled = settings != null ? settings.getFsrsEnabled() : null;
        return enabled != null && enabled == 1;
    }

    private int resolveReviewCandidateLimit(int groupSize) {
        int k = groupSize * Defaults.REVIEW_CANDIDATE_MULTIPLIER;
        if (k < groupSize)
            k = groupSize;
        return Math.min(k, Defaults.MAX_GROUP_SIZE);
    }

    private double safeReviewRetrievability(UserSettings settings, ReviewCandidateRow row) {
        String json = row != null ? row.getFsrsState() : null;
        if (json == null || json.trim().isEmpty()) {
            return 0.0d;
        }
        try {

            Card card = Card.fromJson(json);
            return fsrsEngine.retrievability(settings, card);
        } catch (Exception e) {
            return 0.0d;
        }
    }

    private void batchInsertGroupItems(Long userId, Long groupId, List<Long> wordIds, LocalDateTime now) {
        if (wordIds == null || wordIds.isEmpty()) {
            return;
        }
        int order = 1;
        List<StudyGroupItem> items = new ArrayList<>(wordIds.size());
        for (Long wordId : wordIds) {
            StudyGroupItem item = new StudyGroupItem();
            item.setGroupId(groupId);
            item.setUserId(userId);
            item.setWordId(wordId);
            item.setOrderNo(order++);
            item.setItemStatus(StudyGroupItemStatus.PENDING.name());
            item.setCreatedAt(now);
            item.setUpdatedAt(now);
            items.add(item);
        }
        itemMapper.insertBatch(items);
    }

    private StudyGroupItemResp toItemResp(StudyGroupItemWordRow r) {
        return new StudyGroupItemResp(
                r.getWordId(),
                r.getOrderNo(),
                r.getItemStatus(),
                r.getWord(),
                r.getPhoneticUk(),
                r.getPhoneticUs(),
                r.getCoreMeaning());
    }

}
