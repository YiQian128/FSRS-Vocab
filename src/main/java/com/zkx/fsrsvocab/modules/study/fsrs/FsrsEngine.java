package com.zkx.fsrsvocab.modules.study.fsrs;

import com.zkx.fsrsvocab.common.api.ErrorCode;
import com.zkx.fsrsvocab.common.exception.BizException;
import com.zkx.fsrsvocab.modules.auth.entity.UserSettings;
import lombok.extern.slf4j.Slf4j;
import io.github.openspacedrepetition.Card;
import io.github.openspacedrepetition.CardAndReviewLog;
import io.github.openspacedrepetition.Rating;
import io.github.openspacedrepetition.Scheduler;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.time.Instant;
/**
 * FSRS算法引擎适配层
 * <p>
 * 封装FSRS(Free Spaced Repetition Scheduler)算法的调用逻辑,负责:
 * <ul>
 *   <li>将业务层的评分(1-4)转换为FSRS的Rating枚举</li>
 *   <li>管理Card状态的序列化和反序列化</li>
 *   <li>调用FSRS算法计算下次复习时间和记忆参数</li>
 *   <li>计算单词的可提取性(retrievability)</li>
 * </ul>
 * <p>
 * 该类使用java-fsrs库实现算法逻辑,避免在业务层直接操作算法细节
 */
@Slf4j
@Component
public class FsrsEngine {

    private final FsrsSchedulerFactory schedulerFactory;

    public FsrsEngine(FsrsSchedulerFactory schedulerFactory) {
        this.schedulerFactory = schedulerFactory;
    }

    /**
     * 创建新卡片
     * <p>
     * 为新学习的单词创建初始FSRS卡片状态
     *
     * @return 初始化的Card对象
     */
    public Card newCard() {
        return Card.builder().build();
    }

    /**
     * 从JSON恢复卡片状态
     * <p>
     * 将数据库中存储的fsrs_state JSON字符串反序列化为Card对象。
     * 如果JSON为空或解析失败,则返回新卡片。
     *
     * @param fsrsStateJson FSRS状态的JSON字符串
     * @return 恢复的Card对象,解析失败时抛出异常
     * @throws BizException 当JSON格式错误时
     */
    public Card restoreCard(String fsrsStateJson) {
    if (!StringUtils.hasText(fsrsStateJson)) {
        return newCard();
    }
    try {
        return Card.fromJson(fsrsStateJson);
    } catch (Exception e) {
        String sample = fsrsStateJson.length() > 200 ? fsrsStateJson.substring(0, 200) + "..." : fsrsStateJson;
        log.warn("FSRS state json parse failed. sample={}", sample, e);
        throw BizException.of(ErrorCode.FSRS_STATE_CORRUPTED);
    }
}

    /**
     * 执行复习并更新卡片状态
     * <p>
     * 根据用户评分调用FSRS算法,计算新的记忆参数和下次复习时间
     *
     * @param settings 用户的FSRS参数设置
     * @param card 当前卡片状态
     * @param grade 用户评分(1-4)
     * @return 包含更新后卡片状态和复习日志的对象
     */
    public CardAndReviewLog review(UserSettings settings, Card card, int grade) {
        Rating rating = toRating(grade);
        Scheduler scheduler = schedulerFactory.build(settings);
        return scheduler.reviewCard(card, rating);
    }

    /**
     * 执行复习并更新卡片状态(带时间戳和耗时)
     * <p>
     * 与review方法类似,但允许指定复习时间和耗时,用于更精确的算法计算
     *
     * @param settings 用户的FSRS参数设置
     * @param card 当前卡片状态
     * @param grade 用户评分(1-4)
     * @param reviewAt 复习时间戳
     * @param reviewDurationMs 复习耗时(毫秒)
     * @return 包含更新后卡片状态和复习日志的对象
     */
    public CardAndReviewLog review(UserSettings settings, Card card, int grade, Instant reviewAt, Integer reviewDurationMs) {
        Rating rating = toRating(grade);
        Scheduler scheduler = schedulerFactory.build(settings);
        return scheduler.reviewCard(card, rating, reviewAt, reviewDurationMs);
    }

    /**
     * 计算卡片的可提取性
     * <p>
     * 可提取性(retrievability)表示当前时刻用户能够回忆起该单词的概率,
     * 取值范围0-1,值越大表示记忆越牢固
     *
     * @param settings 用户的FSRS参数设置
     * @param card 当前卡片状态
     * @return 可提取性值(0-1)
     */
    public double retrievability(UserSettings settings, Card card) {
        Scheduler scheduler = schedulerFactory.build(settings);
        return scheduler.getCardRetrievability(card);
    }

    /**
     * 将业务评分转换为FSRS的Rating枚举
     *
     * @param grade 业务评分(1=Again, 2=Hard, 3=Good, 4=Easy)
     * @return FSRS的Rating枚举
     * @throws BizException 当评分不在1-4范围内时
     */
    private Rating toRating(int grade) {
        return switch (grade) {
            case 1 -> Rating.AGAIN;
            case 2 -> Rating.HARD;
            case 3 -> Rating.GOOD;
            case 4 -> Rating.EASY;
            default -> throw BizException.of(ErrorCode.PARAM_ERROR);
        };
    }
}
