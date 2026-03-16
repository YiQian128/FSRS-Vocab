package com.zkx.fsrsvocab.common.api;

import lombok.Getter;

/**
 * ErrorCode：业务错误码枚举。
 * <p>
 * 作为前后端/日志的统一契约：Controller 发生 BizException 时会由 GlobalExceptionHandler 转换为
 * ApiResponse。
 */

@Getter
public enum ErrorCode {

    OK(0, "OK"),

    PARAM_ERROR(40001, "参数错误"),

    EMAIL_CODE_INVALID(41001, "验证码无效或已过期"),
    EMAIL_CODE_RATE_LIMIT(41002, "发送过于频繁，请稍后再试"),
    USER_EMAIL_EXISTS(41003, "邮箱已被注册"),
    USER_NICKNAME_EXISTS(41004, "昵称已被占用"),
    USER_NOT_FOUND(41005, "用户不存在"),
    PASSWORD_WRONG(41006, "密码错误"),

    AUTH_UNAUTHORIZED(41007, "未登录或登录已过期"),
    AUTH_FORBIDDEN(41008, "无权限访问"),
    LOGIN_FAILED(41009, "账号或密码错误"),
    EMAIL_SEND_FAILED(41010, "验证码发送失败，请稍后重试"),

    WORDBOOK_NOT_FOUND(42001, "词书不存在"),
    WORD_NOT_FOUND(42002, "单词不存在"),
    WORDBOOK_ID_INVALID(42003, "词书ID非法"),

    SETTINGS_LOCKED_BY_STUDY_GROUP(43001, "存在未完成的学习批次，当前设置暂不可修改"),
    STUDY_GROUP_NOT_FOUND(43002, "学习批次不存在"),

    STUDY_REVIEW_REQUIRED(43003, "当前存在到期复习，请先完成复习"),
    STUDY_NO_NEW_WORDS(43004, "当前词书没有可学习的新单词"),
    STUDY_NO_DUE_REVIEW(43005, "当前没有到期复习"),
    STUDY_NO_ACTIVE_GROUP(43006, "当前没有进行中的学习批次"),
    STUDY_WORD_NOT_IN_GROUP(43007, "该单词不属于当前批次"),
    STUDY_ITEM_ALREADY_DONE(43008, "该单词已在本批次完成"),

    NOT_DUE_YET(43009, "学习步未到，请稍后再试"),
    INVALID_GRADE(43010, "评分不合法（仅支持 1~4）"),
    GROUP_MISMATCH(43011, "当前题目与应答题目不一致，请刷新后重试"),
    STUDY_NEXT_ITEM_MISMATCH(43014, "当前题目与应答题目不一致，请刷新后重试"),
    REQUEST_ID_REQUIRED(43012, "requestId 不能为空，请为每次提交评分生成唯一 requestId"),
    REQUEST_IN_PROGRESS(43013, "相同 requestId 的请求正在处理中，请稍后重试"),

    INVALID_LEARNING_STEPS(43015, "learningSteps 不合法（FSRS 模式下每步必须 < 1 天，且步数 ≤ 5）"),
    INVALID_RELEARNING_STEPS(43016, "relearningSteps 不合法（FSRS 模式下每步必须 < 1 天，且步数 ≤ 5）"),
    INVALID_LEARN_AHEAD(43017, "learnAheadMinutes 不合法（范围 0~60）"),

    FSRS_STATE_CORRUPTED(43018, "FSRS 状态数据损坏，请重置该单词的学习进度"),
    /** 用户点击「复习」但当前存在进行中的学新词组，需先完成或从学习页继续 */
    STUDY_ACTIVE_GROUP_IS_NEW(43019, "请先完成当前学新词组，再开始复习"),
    /** 用户点击「学新词」但当前存在进行中的复习组，需先完成或从学习页继续 */
    STUDY_ACTIVE_GROUP_IS_REVIEW(43020, "请先完成当前复习组，再开始学新词"),

    SYSTEM_ERROR(50000, "系统异常");

    private final int code;
    private final String message;

    ErrorCode(int code, String message) {
        this.code = code;
        this.message = message;
    }
}
