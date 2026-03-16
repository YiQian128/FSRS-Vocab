package com.zkx.fsrsvocab.modules.words.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * WordListItemResp：words 模块的接口数据结构（请求/响应）。
 * <p>
 * 仅承载数据；字段含义与取值约束在 Controller/Service 的注释中定义。
 * <p>
 * 源码位置：`src/main/java/com/zkx/fsrsvocab/modules/words/dto/WordListItemResp.java`
 */

@Data
@AllArgsConstructor
public class WordListItemResp {

    /** 单词 ID（dict_word.word_id） */
    private Long wordId;

    private Integer seqNo;

    private Integer indexInList;

    private String word;

    private String coreMeaning;

    private String phoneticUk;

    private String phoneticUs;

    private String audioUk;

    private String audioUs;

    private String userStatus;

    /** 到期时间（UTC ISO8601） */
    private java.time.Instant dueAt;
}
