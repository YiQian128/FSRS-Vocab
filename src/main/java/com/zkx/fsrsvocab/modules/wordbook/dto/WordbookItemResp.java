package com.zkx.fsrsvocab.modules.wordbook.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class WordbookItemResp {
    private Long id;
    private String code;
    private String name;
    private String level;
    private String description;
    private Long totalWords;
    private Boolean current;
    private Long reviewStageWords;
}
