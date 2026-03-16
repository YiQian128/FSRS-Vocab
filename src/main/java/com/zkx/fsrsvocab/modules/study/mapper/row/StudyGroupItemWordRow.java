package com.zkx.fsrsvocab.modules.study.mapper.row;

import lombok.Data;

import java.time.LocalDateTime;
/**
 * StudyGroupItemWordRow：学习组条目与单词联查 SQL 结果集载体 POJO。
 * <p>
 * 用于承载 MyBatis 自定义 SQL 的查询结果行，不直接映射到单张表。
 */


@Data
public class StudyGroupItemWordRow {

    private Long itemId;
    private Long groupId;
    private Long wordId;

    private Integer orderNo;


    private String itemStatus;


    private Integer grade;


    private LocalDateTime reviewedAt;

    private String word;

    private String phoneticUk;
    private String phoneticUs;

    private String coreMeaning;
}
