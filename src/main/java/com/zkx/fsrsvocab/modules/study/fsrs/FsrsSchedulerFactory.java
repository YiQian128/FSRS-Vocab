package com.zkx.fsrsvocab.modules.study.fsrs;

import com.zkx.fsrsvocab.modules.auth.entity.UserSettings;
import io.github.openspacedrepetition.Scheduler;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Duration;
/**
 * FSRS调度器工厂
 * <p>
 * 根据用户设置创建配置好的FSRS Scheduler实例。
 * 负责解析和应用用户的FSRS参数配置,包括:
 * <ul>
 *   <li>期望保留率(desired retention): 目标记忆保持概率</li>
 *   <li>学习步骤(learning steps): 新词学习的时间间隔序列</li>
 *   <li>重学步骤(relearning steps): 遗忘后重学的时间间隔序列</li>
 *   <li>最大间隔(max interval): 复习间隔的上限天数</li>
 *   <li>模糊化(fuzz): 是否对复习时间添加随机偏移</li>
 * </ul>
 */
@Component
public class FsrsSchedulerFactory {


    private static final double DEFAULT_DESIRED_RETENTION = 0.90;
    private static final int DEFAULT_MAX_INTERVAL_DAYS = 3650;
    private static final boolean DEFAULT_FUZZ_ENABLED = true;

    private static final String DEFAULT_LEARNING_STEPS = "10m,30m";
    private static final String DEFAULT_RELEARNING_STEPS = "10m";

    /**
     * 构建FSRS调度器
     * <p>
     * 根据用户设置创建Scheduler实例,未配置的参数使用默认值
     *
     * @param settings 用户设置
     * @return 配置好的Scheduler实例
     */
    public Scheduler build(UserSettings settings) {
        double desiredRetention = resolveDesiredRetention(settings);
        int maxInterval = resolveMaxIntervalDays(settings);
        boolean fuzz = resolveFuzzEnabled(settings);

        Duration[] learningSteps = FsrsStepParser.parseSteps(resolveLearningSteps(settings));
        Duration[] relearningSteps = FsrsStepParser.parseSteps(resolveRelearningSteps(settings));


        if (learningSteps.length == 0) {
            learningSteps = FsrsStepParser.parseSteps(DEFAULT_LEARNING_STEPS);
        }
        if (relearningSteps.length == 0) {
            relearningSteps = FsrsStepParser.parseSteps(DEFAULT_RELEARNING_STEPS);
        }


        return Scheduler.builder()
                .desiredRetention(desiredRetention)
                .learningSteps(learningSteps)
                .relearningSteps(relearningSteps)
                .maximumInterval(maxInterval)
                .enableFuzzing(fuzz)
                .build();
    }

    private double resolveDesiredRetention(UserSettings s) {
        if (s == null) {
            return DEFAULT_DESIRED_RETENTION;
        }
        BigDecimal v = s.getFsrsDesiredRetention();
        if (v == null) {
            return DEFAULT_DESIRED_RETENTION;
        }
        return v.doubleValue();
    }

    private int resolveMaxIntervalDays(UserSettings s) {
        if (s == null || s.getFsrsMaxIntervalDays() == null) {
            return DEFAULT_MAX_INTERVAL_DAYS;
        }
        int v = s.getFsrsMaxIntervalDays();

        if (v < 1) {
            return DEFAULT_MAX_INTERVAL_DAYS;
        }
        return v;
    }

    private boolean resolveFuzzEnabled(UserSettings s) {
        if (s == null || s.getFsrsFuzzEnabled() == null) {
            return DEFAULT_FUZZ_ENABLED;
        }
        return s.getFsrsFuzzEnabled() != 0;
    }

    private String resolveLearningSteps(UserSettings s) {
        if (s == null) {
            return DEFAULT_LEARNING_STEPS;
        }
        String steps = s.getLearningSteps();
        if (steps == null || steps.trim().isEmpty()) {
            return DEFAULT_LEARNING_STEPS;
        }
        return steps.trim();
    }

    private String resolveRelearningSteps(UserSettings s) {
        if (s == null) {
            return DEFAULT_RELEARNING_STEPS;
        }
        String steps = s.getRelearningSteps();
        if (steps == null || steps.trim().isEmpty()) {
            return DEFAULT_RELEARNING_STEPS;
        }
        return steps.trim();
    }
}
