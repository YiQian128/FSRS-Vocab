package com.zkx.fsrsvocab.modules.words.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
/**
 * WordDetailResp：words 模块的接口数据结构（请求/响应）。
 * <p>
 * 仅承载数据；字段含义与取值约束在 Controller/Service 的注释中定义。
 * <p>源码位置：`src/main/java/com/zkx/fsrsvocab/modules/words/dto/WordDetailResp.java`
 */


@Data
@AllArgsConstructor
public class WordDetailResp {


    /** 单词 ID（dict_word.word_id） */
    private Long wordId;

    /** 词书 ID（wordbook.id） */
    private Long wordbookId;

    private Integer seqNo;

    private String word;

    private String level;

    private String phoneticUk;

    private String phoneticUs;

    private String audioUk;

    private String audioUs;

    private String coreMeaning;

    private String examMeaning;

    private String fullMeaning;

    private String morpheme;

    private String etymologyStory;

    private String examFrequency;

    private String examExamples;

    private String extraExamples;

    private String inflections;

    private String derivSynAnt;

    private String collocations;

    private String examContextData;

    private String examInflectionData;

    private String examCollocationData;
}
