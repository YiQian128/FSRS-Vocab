package com.zkx.fsrsvocab.modules.words.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

@Data
public class WordSearchResp {

    @Schema(description = "词书 ID")
    private Long wordbookId;

    @Schema(description = "当前视图 (ALL, NEW, REVIEW, etc)")
    private String view;

    @Schema(description = "Current sort: SEQUENCE / RETENTION / DUE_AT")
    private String sort;

    @Schema(description = "当前页码")
    private Integer page;

    @Schema(description = "每页大小")
    private Integer pageSize;

    @Schema(description = "总页数")
    private Long totalPages;

    @Schema(description = "总记录数")
    private Long totalWords;

    @Schema(description = "单词列表 (分页)")
    private List<WordListItemResp> items;
}
