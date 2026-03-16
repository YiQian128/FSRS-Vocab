package com.zkx.fsrsvocab.common.constants;
/**
 * Defaults：系统默认值常量集合。
 * <p>
 * 用于在不依赖数据库默认值的情况下，在业务层显式设置关键默认参数。
 * <p>源码位置：`src/main/java/com/zkx/fsrsvocab/common/constants/Defaults.java`
 */
public final class Defaults {

    /** 默认词书ID */
    public static final long DEFAULT_WORDBOOK_ID = 1L;

    /**
     * 学习批次最大大小限制
     * <p>
     * 用于限制单次学习批次的最大单词数量，防止批次过大影响性能和用户体验
     */
    public static final int MAX_GROUP_SIZE = 200;

    /** 默认学习批次大小 */
    public static final int DEFAULT_GROUP_SIZE = 20;

    /** 列表页默认每页大小 */
    public static final int DEFAULT_LIST_PAGE_SIZE = 50;

    /** 列表页最大每页大小 */
    public static final int MAX_LIST_PAGE_SIZE = 200;

    /** 列表页最小每页大小 */
    public static final int MIN_LIST_PAGE_SIZE = 10;

    /** 默认提前学习时间(分钟) */
    public static final int DEFAULT_LEARN_AHEAD_MINUTES = 20;

    /** 最大提前学习时间(分钟) */
    public static final int MAX_LEARN_AHEAD_MINUTES = 60;

    /** 复习候选词倍数(用于FSRS排序) */
    public static final int REVIEW_CANDIDATE_MULTIPLIER = 5;

    private Defaults() {
    }
}
