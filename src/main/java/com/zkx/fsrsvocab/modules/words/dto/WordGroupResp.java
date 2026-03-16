package com.zkx.fsrsvocab.modules.words.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

@Data
public class WordGroupResp {

    @Schema(description = "词书 ID")
    private Long wordbookId;

    @Schema(description = "分组大小")
    private Integer groupSize;

    @Schema(description = "总列表数 (Lists)")
    private Integer totalLists;

    @Schema(description = "总单词数 (In this group/view context)")
    private Long totalWords;

    @Schema(description = "当前 List 编号")
    private Integer currentListNo;

    @Schema(description = "单词列表 (本组)")
    private List<WordListItemResp> items;
}
