package com.zkx.fsrsvocab.modules.words.dto;
/**
 * WordListView：words 模块的接口数据结构（请求/响应）。
 * <p>
 * 仅承载数据；字段含义与取值约束在 Controller/Service 的注释中定义。
 * <p>源码位置：`src/main/java/com/zkx/fsrsvocab/modules/words/dto/WordListView.java`
 */


public enum WordListView {

    ALL,
    NEW,
    REVIEW,
    LEARNING;

    public static WordListView fromNullable(String v) {
        if (v == null || v.isBlank()) {
            return ALL;
        }
        String x = v.trim().toUpperCase();
        for (WordListView e : values()) {
            if (e.name().equals(x)) {
                return e;
            }
        }
        return ALL;
    }
}
