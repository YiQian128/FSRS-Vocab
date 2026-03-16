package com.zkx.fsrsvocab.modules.study.dto;


import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Data;

import java.time.LocalDateTime;
/**
 * StudyNextResp：study 模块的接口数据结构（请求/响应）。
 * <p>
 * 仅承载数据；字段含义与取值约束在 Controller/Service 的注释中定义。
 * <p>源码位置：`src/main/java/com/zkx/fsrsvocab/modules/study/dto/StudyNextResp.java`
 */


@JsonIgnoreProperties(ignoreUnknown = true)
@Data
@AllArgsConstructor
public class StudyNextResp {


    /** 学习批次 ID（study_group.id） */
    private Long groupId;


    /** 业务字段 */
    private String groupType;


    /** 状态值（见对应枚举） */
    private String status;


    /** 总数量 */
    private Integer totalCount;


    /** 已完成数量 */
    private Integer doneCount;


    /** 业务字段 */
    private StudyGroupItemResp nextItem;


    /** 时间戳字段 */
    private LocalDateTime nextDueAt;
}
