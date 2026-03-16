package com.zkx.fsrsvocab.modules.wordbook.dto;

import lombok.Data;

@Data
public class WordbookWithCountRow {
    private Long id;
    private String code;
    private String name;
    private String level;
    private String description;
    private Long totalWords;
    private Long reviewStageWords;
}
