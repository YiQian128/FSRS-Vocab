package com.zkx.fsrsvocab.modules.words.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;
/**
 * DictWord：数据库表 `dict_word` 的实体映射。
 * <p>
 * 字段结构以 Flyway 迁移脚本为准；关键状态字段（如 status/due_at）应在 Service 层更新。
 * <p>源码位置：`src/main/java/com/zkx/fsrsvocab/modules/words/entity/DictWord.java`
 */


@Data
@TableName("dict_word")
public class DictWord {

    /** 单词 ID（dict_word.word_id） */
    @TableId(type = IdType.AUTO)
    @TableField("word_id")
    private Long wordId;

    /** 词书 ID（wordbook.id） */
    @TableField("wordbook_id")
    private Long wordbookId;

    @TableField("seq_no")
    private Integer seqNo;

    private String word;

    private String level;

    @TableField("phonetic_uk")
    private String phoneticUk;

    @TableField("phonetic_us")
    private String phoneticUs;

    @TableField("audio_uk")
    private String audioUk;

    @TableField("audio_us")
    private String audioUs;

    @TableField("core_meaning")
    private String coreMeaning;

    @TableField("exam_meaning")
    private String examMeaning;

    @TableField("full_meaning")
    private String fullMeaning;

    private String morpheme;

    @TableField("etymology_story")
    private String etymologyStory;

    @TableField("exam_frequency")
    private String examFrequency;

    @TableField("exam_examples")
    private String examExamples;

    @TableField("extra_examples")
    private String extraExamples;

    private String inflections;

    @TableField("deriv_syn_ant")
    private String derivSynAnt;

    private String collocations;

    @TableField("exam_context_data")
    private String examContextData;

    @TableField("exam_inflection_data")
    private String examInflectionData;

    @TableField("exam_collocation_data")
    private String examCollocationData;

    /** 创建时间 */
    @TableField("created_at")
    private LocalDateTime createdAt;

    /** 更新时间 */
    @TableField("updated_at")
    private LocalDateTime updatedAt;
}
