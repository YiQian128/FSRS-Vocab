package com.zkx.fsrsvocab.modules.ws.model;

/**
 * Batch 1：命令类型注册表（仅骨架，无业务绑定）。
 */
public enum WsCommandType {
    STUDY_SYNC,
    STUDY_START_NEW,
    STUDY_START_REVIEW,
    STUDY_GRADE,
    DASHBOARD_SYNC,
    SETTINGS_SYNC,
    SETTINGS_UPDATE,
    WORDBOOK_SWITCH
}
