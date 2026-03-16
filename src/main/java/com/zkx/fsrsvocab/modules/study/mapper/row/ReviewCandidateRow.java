package com.zkx.fsrsvocab.modules.study.mapper.row;

import lombok.Data;

import java.time.LocalDateTime;
/**
 * ReviewCandidateRow：复习候选词 SQL 结果集载体 POJO。
 * <p>
 * 用于承载 MyBatis 自定义 SQL 的查询结果行，不直接映射到单张表。
 */


@Data
public class ReviewCandidateRow {
  private Long wordId;
  private LocalDateTime dueAt;
  private String fsrsState;
}
