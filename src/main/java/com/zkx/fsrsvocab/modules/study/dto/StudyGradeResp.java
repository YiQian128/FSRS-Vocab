package com.zkx.fsrsvocab.modules.study.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * StudyGradeResp：study 模块的接口数据结构（请求/响应）。
 * <p>
 * 仅承载数据；字段含义与取值约束在 Controller/Service 的注释中定义。
 * <p>
 * 源码位置：`src/main/java/com/zkx/fsrsvocab/modules/study/dto/StudyGradeResp.java`
 */

@JsonIgnoreProperties(ignoreUnknown = true)
@Data
@AllArgsConstructor
@NoArgsConstructor
public class StudyGradeResp {

    /** 单词 ID（dict_word.word_id） */
    private Long wordId;

    /** 业务字段 */
    private Integer rating;

    /** 业务字段 */
    private String prevStatus;

    /** 业务字段 */
    private String nextStatus;

    /**
     * 到期时间（用于判断是否应出题）
     * <p>
     * 注意：此时间为 用户本地时间（User Local Time），已根据用户设置的时区转换。
     */
    private LocalDateTime dueAt;

    /** 业务字段 */
    private StudyGroupResp group;
}
