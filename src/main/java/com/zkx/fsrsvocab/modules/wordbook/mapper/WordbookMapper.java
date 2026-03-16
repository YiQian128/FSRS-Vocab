package com.zkx.fsrsvocab.modules.wordbook.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.zkx.fsrsvocab.modules.wordbook.dto.WordbookWithCountRow;
import com.zkx.fsrsvocab.modules.wordbook.entity.Wordbook;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface WordbookMapper extends BaseMapper<Wordbook> {

    @Select("""
            SELECT wb.id,
                   wb.code,
                   wb.name,
                   wb.level,
                   wb.description,
                   COALESCE(cnt.total_words, 0) AS total_words,
                   COALESCE(progress.review_stage_words, 0) AS review_stage_words
            FROM wordbook wb
            LEFT JOIN (
                SELECT wordbook_id, COUNT(*) AS total_words
                FROM dict_word
                GROUP BY wordbook_id
            ) cnt ON cnt.wordbook_id = wb.id
            LEFT JOIN (
                SELECT dw.wordbook_id, COUNT(*) AS review_stage_words
                FROM dict_word dw
                JOIN user_word_state uws
                  ON uws.word_id = dw.word_id
                 AND uws.user_id = #{userId}
                WHERE uws.status IN ('REVIEW', 'SUSPENDED')
                GROUP BY dw.wordbook_id
            ) progress ON progress.wordbook_id = wb.id
            ORDER BY wb.id ASC
            """)
    List<WordbookWithCountRow> selectWordbooksWithCount(@Param("userId") Long userId);
}
