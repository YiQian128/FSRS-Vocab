package com.zkx.fsrsvocab.modules.study.dto;


import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
/**
 * StudyGroupItemResp：study 模块的接口数据结构（请求/响应）。
 * <p>
 * 仅承载数据；字段含义与取值约束在 Controller/Service 的注释中定义。
 * <p>源码位置：`src/main/java/com/zkx/fsrsvocab/modules/study/dto/StudyGroupItemResp.java`
 */


@JsonIgnoreProperties(ignoreUnknown = true)
@Data
@AllArgsConstructor
@NoArgsConstructor
public class StudyGroupItemResp {


    /** 单词 ID（dict_word.word_id） */
    private Long wordId;


    /** 业务字段 */
    private Integer orderNo;


    /** 业务字段 */
    private String itemStatus;


    /** 业务字段 */
    private String word;


    /** 业务字段 */
    private String phoneticUk;


    /** 业务字段 */
    private String phoneticUs;


    /** 业务字段 */
    private String coreMeaning;
}
