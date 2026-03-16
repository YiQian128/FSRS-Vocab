package com.zkx.fsrsvocab.modules.ws.model;

/**
 * Batch 1：事件类型注册表（仅骨架，无业务绑定）。
 */
public enum WsEventType {
    STUDY_STATE,
    STUDY_GRADE_RESULT,
    DASHBOARD_STATE,
    HEATMAP_FULL,
    HEATMAP_POINT_PATCH,
    WORD_STATE_PATCH,
    SETTINGS_UPDATED,
    WORDBOOK_SWITCHED,
    /**
     * 命令的会话级确认（发往 /user/queue/reply）。
     */
    ACK,
    ERROR
}
