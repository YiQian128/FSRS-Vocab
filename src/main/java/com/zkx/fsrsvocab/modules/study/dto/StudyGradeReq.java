package com.zkx.fsrsvocab.modules.study.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
/**
 * StudyGradeReq：study 模块的接口数据结构（请求/响应）。
 * <p>
 * 仅承载数据；字段含义与取值约束在 Controller/Service 的注释中定义。
 * <p>源码位置：`src/main/java/com/zkx/fsrsvocab/modules/study/dto/StudyGradeReq.java`
 */


@Data
public class StudyGradeReq {

    @NotNull(message = "wordId不能为空")


    /** 单词 ID（dict_word.word_id） */
    private Long wordId;

    @NotNull(message = "grade不能为空")
    @Min(value = 1, message = "grade最小为1")
    @Max(value = 4, message = "grade最大为4")


    /** 评分等级（again/hard/good/easy） */
    private Integer grade;

    @NotBlank(message = "requestId不能为空")


    /** 客户端请求幂等标识（同一请求重复提交应重放响应） */
    private String requestId;


    /** 业务字段 */
    private Integer reviewDurationMs;
}
