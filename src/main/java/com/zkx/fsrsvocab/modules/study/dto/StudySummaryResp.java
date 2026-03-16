package com.zkx.fsrsvocab.modules.study.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
/**
 * StudySummaryResp：study 模块的接口数据结构（请求/响应）。
 * <p>
 * 仅承载数据；字段含义与取值约束在 Controller/Service 的注释中定义。
 * <p>源码位置：`src/main/java/com/zkx/fsrsvocab/modules/study/dto/StudySummaryResp.java`
 */


@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StudySummaryResp {


    /** 计数字段 */
    private Integer dueCount;


    /** 计数字段 */
    private Integer newAvailableCount;


    /** 布尔开关 */
    private Boolean hasActiveGroup;


    /** 业务字段 */
    private String activeGroupType;


    /** 时间戳字段 */
    private LocalDateTime nextDueAt;
}
