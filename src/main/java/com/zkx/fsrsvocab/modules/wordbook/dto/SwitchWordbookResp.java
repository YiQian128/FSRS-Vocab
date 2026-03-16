package com.zkx.fsrsvocab.modules.wordbook.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
/**
 * SwitchWordbookResp：wordbook 模块的接口数据结构（请求/响应）。
 * <p>
 * 仅承载数据；字段含义与取值约束在 Controller/Service 的注释中定义。
 * <p>源码位置：`src/main/java/com/zkx/fsrsvocab/modules/wordbook/dto/SwitchWordbookResp.java`
 */


@Data
@AllArgsConstructor
public class SwitchWordbookResp {


    /** 当前词书 ID（用于列表/学习上下文） */
    private Long currentWordbookId;


    /** 业务字段 */
    private String currentWordbookName;
}
