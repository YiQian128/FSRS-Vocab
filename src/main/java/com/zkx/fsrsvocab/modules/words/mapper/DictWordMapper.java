package com.zkx.fsrsvocab.modules.words.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.zkx.fsrsvocab.modules.words.dto.DictWordListRow;
import com.zkx.fsrsvocab.modules.words.entity.DictWord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
/**
 * DictWordMapper：words 模块的 MyBatis-Plus Mapper。
 * <p>
 * 用于访问数据库表与执行自定义 SQL；复杂业务更新应由 Service 统一封装。
 * <p>源码位置：`src/main/java/com/zkx/fsrsvocab/modules/words/mapper/DictWordMapper.java`
 */


@Mapper
public interface DictWordMapper extends BaseMapper<DictWord> {

    @Select("""
            <script>
            SELECT
              w.word_id,
              w.wordbook_id,
              w.seq_no,
              w.word,
              w.level,
              w.phonetic_uk,
              w.phonetic_us,
              w.audio_uk,
              w.audio_us,
              w.core_meaning,
              <choose>
                <when test="userId != null">
                  COALESCE(u.status, 'NEW') AS user_status,
                  u.due_at
                </when>
                <otherwise>
                  'NEW' AS user_status,
                  NULL AS due_at
                </otherwise>
              </choose>
            FROM dict_word w
            <if test="userId != null">
              LEFT JOIN user_word_state u
                ON u.user_id = #{userId}
               AND u.word_id = w.word_id
            </if>
            WHERE w.wordbook_id = #{wordbookId}

            <if test="view == 'NEW' and userId != null">
              AND (u.status IS NULL OR u.status = 'NEW')
            </if>
            <if test="view == 'REVIEW' and userId != null">
              AND u.status = 'REVIEW'
            </if>
            <if test="view == 'REVIEW' and userId == null">
              AND 1=0
            </if>
            <if test="view == 'LEARNING' and userId != null">
              AND u.status IN ('LEARNING', 'RELEARNING')
            </if>
            <if test="view == 'LEARNING' and userId == null">
              AND 1=0
            </if>

            <choose>
              <when test="sort == 'RETENTION' and userId != null">
                ORDER BY
                  CASE COALESCE(u.status, 'NEW')
                    WHEN 'SUSPENDED' THEN 5
                    WHEN 'REVIEW' THEN 4
                    WHEN 'RELEARNING' THEN 3
                    WHEN 'LEARNING' THEN 2
                    WHEN 'NEW' THEN 1
                    ELSE 0
                  END DESC,
                  u.due_at DESC,
                  w.seq_no ASC
              </when>
              <when test="sort == 'DUE_AT' and userId != null">
                ORDER BY (u.due_at IS NULL) ASC, u.due_at ASC, w.seq_no ASC
              </when>
              <when test="view == 'REVIEW' and userId != null">
                ORDER BY (u.due_at IS NULL) ASC, u.due_at ASC, w.seq_no ASC
              </when>
              <otherwise>
                ORDER BY w.seq_no ASC
              </otherwise>
            </choose>

            LIMIT #{limit} OFFSET #{offset}
            </script>
            """)
    List<DictWordListRow> selectListRows(
            @Param("userId") Long userId,
            @Param("wordbookId") Long wordbookId,
            @Param("view") String view,
            @Param("sort") String sort,
            @Param("offset") Integer offset,
            @Param("limit") Integer limit
    );

    @Select("""
            <script>
            SELECT COUNT(1)
            FROM dict_word w
            <if test="userId != null">
              LEFT JOIN user_word_state u
                ON u.user_id = #{userId}
               AND u.word_id = w.word_id
            </if>
            WHERE w.wordbook_id = #{wordbookId}

            <if test="view == 'NEW' and userId != null">
              AND (u.status IS NULL OR u.status = 'NEW')
            </if>
            <if test="view == 'REVIEW' and userId != null">
              AND u.status = 'REVIEW'
            </if>
            <if test="view == 'REVIEW' and userId == null">
              AND 1=0
            </if>
            <if test="view == 'LEARNING' and userId != null">
              AND u.status IN ('LEARNING', 'RELEARNING')
            </if>
            <if test="view == 'LEARNING' and userId == null">
              AND 1=0
            </if>
            </script>
            """)
    Long countListRows(
            @Param("userId") Long userId,
            @Param("wordbookId") Long wordbookId,
            @Param("view") String view
    );
}
