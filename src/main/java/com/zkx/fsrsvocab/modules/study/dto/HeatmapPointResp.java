package com.zkx.fsrsvocab.modules.study.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
/**
 * HeatmapPointResp：study 模块的接口数据结构（请求/响应）。
 * <p>
 * 仅承载数据；字段含义与取值约束在 Controller/Service 的注释中定义。
 * <p>源码位置：`src/main/java/com/zkx/fsrsvocab/modules/study/dto/HeatmapPointResp.java`
 */


@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class HeatmapPointResp {


    /** 业务字段 */
    private LocalDate statDate;


    /** 业务字段 */
    private Integer newDone;


    /** 业务字段 */
    private Integer reviewDone;


    /** 业务字段 */
    private Integer totalDone;
}
