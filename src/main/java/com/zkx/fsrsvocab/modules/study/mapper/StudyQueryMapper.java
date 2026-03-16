package com.zkx.fsrsvocab.modules.study.mapper;

import com.zkx.fsrsvocab.modules.study.mapper.row.StudyGroupItemWordRow;
import com.zkx.fsrsvocab.modules.study.mapper.row.ReviewCandidateRow;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
import java.util.List;
/**
 * StudyQueryMapper：study 模块的 MyBatis-Plus Mapper。
 * <p>
 * 用于访问数据库表与执行自定义 SQL；复杂业务更新应由 Service 统一封装。
 * <p>源码位置：`src/main/java/com/zkx/fsrsvocab/modules/study/mapper/StudyQueryMapper.java`
 */


@Mapper
public interface StudyQueryMapper {


    @Select("""
            SELECT dw.word_id
            FROM dict_word dw
            LEFT JOIN user_word_state uws
                   ON uws.user_id = #{userId}
                  AND uws.word_id = dw.word_id
            WHERE dw.wordbook_id = #{wordbookId}
              AND (uws.id IS NULL OR uws.status = 'NEW')
            ORDER BY dw.seq_no ASC
            LIMIT #{limit}
            """)
    List<Long> selectNewWordIds(@Param("userId") Long userId,
                                @Param("wordbookId") Long wordbookId,
                                @Param("limit") int limit);


    @Select("""
            SELECT COUNT(1)
            FROM user_word_state uws
            INNER JOIN dict_word dw ON dw.word_id = uws.word_id
            WHERE uws.user_id = #{userId}
              AND dw.wordbook_id = #{wordbookId}
              AND uws.status = #{reviewStatus}
              AND uws.due_at IS NOT NULL
              AND uws.due_at <= #{now}
            """)
    Long countDueReviewWords(@Param("userId") Long userId,
                             @Param("wordbookId") Long wordbookId,
                             @Param("reviewStatus") String reviewStatus,
                             @Param("now") LocalDateTime now);


    @Select("""
            SELECT uws.word_id
            FROM user_word_state uws
            INNER JOIN dict_word dw ON dw.word_id = uws.word_id
            WHERE uws.user_id = #{userId}
              AND dw.wordbook_id = #{wordbookId}
              AND uws.status = #{reviewStatus}
              AND uws.due_at IS NOT NULL
              AND uws.due_at <= #{now}
            ORDER BY uws.due_at ASC, dw.seq_no ASC
            LIMIT #{limit}
            """)
    List<Long> selectDueReviewWordIds(@Param("userId") Long userId,
                                      @Param("wordbookId") Long wordbookId,
                                      @Param("reviewStatus") String reviewStatus,
                                      @Param("now") LocalDateTime now,
                                      @Param("limit") int limit);


    @Select("""
            SELECT uws.word_id   AS wordId,
                   uws.due_at    AS dueAt,
                   uws.fsrs_state AS fsrsState
            FROM user_word_state uws
            INNER JOIN dict_word dw ON dw.word_id = uws.word_id
            WHERE uws.user_id = #{userId}
              AND dw.wordbook_id = #{wordbookId}
              AND uws.status = #{reviewStatus}
              AND uws.due_at IS NOT NULL
              AND uws.due_at <= #{now}
            ORDER BY uws.due_at ASC, dw.seq_no ASC
            LIMIT #{limit}
            """)
    List<ReviewCandidateRow> selectDueReviewCandidates(@Param("userId") Long userId,
                                                      @Param("wordbookId") Long wordbookId,
                                                      @Param("reviewStatus") String reviewStatus,
                                                      @Param("now") LocalDateTime now,
                                                      @Param("limit") int limit);


    @Select("""
            SELECT sgi.id             AS itemId,
                   sgi.group_id       AS groupId,
                   sgi.word_id        AS wordId,
                   sgi.order_no       AS orderNo,
                   sgi.item_status    AS itemStatus,
                   sgi.grade          AS grade,
                   sgi.reviewed_at    AS reviewedAt,
                   dw.word            AS word,
                   dw.phonetic_uk     AS phoneticUk,
                   dw.phonetic_us     AS phoneticUs,
                   dw.core_meaning    AS coreMeaning
            FROM study_group_item sgi
            INNER JOIN dict_word dw ON dw.word_id = sgi.word_id
            WHERE sgi.group_id = #{groupId}
            ORDER BY sgi.order_no ASC
            """)
    List<StudyGroupItemWordRow> selectGroupItemsWithWord(@Param("groupId") Long groupId);


    @Select("""
            SELECT sgi.id             AS itemId,
                   sgi.group_id       AS groupId,
                   sgi.word_id        AS wordId,
                   sgi.order_no       AS orderNo,
                   sgi.item_status    AS itemStatus,
                   sgi.grade          AS grade,
                   sgi.reviewed_at    AS reviewedAt,
                   dw.word            AS word,
                   dw.phonetic_uk     AS phoneticUk,
                   dw.phonetic_us     AS phoneticUs,
                   dw.core_meaning    AS coreMeaning
            FROM study_group_item sgi
            INNER JOIN user_word_state uws
                    ON uws.user_id = #{userId} AND uws.word_id = sgi.word_id
            INNER JOIN dict_word dw ON dw.word_id = sgi.word_id
            WHERE sgi.group_id = #{groupId}
              AND sgi.item_status = 'PENDING'
              AND uws.status = #{status}
              AND uws.due_at IS NOT NULL
              AND uws.due_at <= #{now}
            ORDER BY uws.due_at ASC, sgi.order_no ASC
            LIMIT 1
            """)
    StudyGroupItemWordRow selectNextDuePendingItemInGroupByStatus(
            @Param("groupId") Long groupId,
            @Param("userId") Long userId,
            @Param("status") String status,
            @Param("now") LocalDateTime now
    );


    @Select("""
            SELECT sgi.word_id
            FROM study_group_item sgi
            INNER JOIN user_word_state uws
                    ON uws.user_id = #{userId} AND uws.word_id = sgi.word_id
            WHERE sgi.group_id = #{groupId}
              AND sgi.item_status = 'PENDING'
              AND uws.status = #{status}
              AND uws.due_at IS NOT NULL
              AND uws.due_at <= #{now}
            ORDER BY uws.due_at ASC, sgi.order_no ASC
            LIMIT 1
            """)
    Long selectNextDuePendingWordIdInGroupByStatus(
            @Param("groupId") Long groupId,
            @Param("userId") Long userId,
            @Param("status") String status,
            @Param("now") LocalDateTime now
    );


    @Select("""
            SELECT sgi.id             AS itemId,
                   sgi.group_id       AS groupId,
                   sgi.word_id        AS wordId,
                   sgi.order_no       AS orderNo,
                   sgi.item_status    AS itemStatus,
                   sgi.grade          AS grade,
                   sgi.reviewed_at    AS reviewedAt,
                   dw.word            AS word,
                   dw.phonetic_uk     AS phoneticUk,
                   dw.phonetic_us     AS phoneticUs,
                   dw.core_meaning    AS coreMeaning
            FROM study_group_item sgi
            INNER JOIN user_word_state uws
                    ON uws.user_id = #{userId} AND uws.word_id = sgi.word_id
            INNER JOIN dict_word dw
                    ON dw.word_id = sgi.word_id
            WHERE sgi.group_id = #{groupId}
              AND sgi.item_status = 'PENDING'
              AND uws.status = #{status}
              AND uws.due_at IS NOT NULL
              AND uws.due_at > #{now}
              AND uws.due_at <= #{cutoff}
            ORDER BY uws.due_at ASC, sgi.order_no ASC
            LIMIT 1
            """)
    StudyGroupItemWordRow selectNextFuturePendingItemInGroupByStatusWithinCutoff(
            @Param("groupId") Long groupId,
            @Param("userId") Long userId,
            @Param("status") String status,
            @Param("now") LocalDateTime now,
            @Param("cutoff") LocalDateTime cutoff
    );


    @Select("""
            SELECT sgi.word_id
            FROM study_group_item sgi
            INNER JOIN user_word_state uws
                    ON uws.user_id = #{userId} AND uws.word_id = sgi.word_id
            WHERE sgi.group_id = #{groupId}
              AND sgi.item_status = 'PENDING'
              AND uws.status = #{status}
              AND uws.due_at IS NOT NULL
              AND uws.due_at > #{now}
              AND uws.due_at <= #{cutoff}
            ORDER BY uws.due_at ASC, sgi.order_no ASC
            LIMIT 1
            """)
    Long selectNextFuturePendingWordIdInGroupByStatusWithinCutoff(
            @Param("groupId") Long groupId,
            @Param("userId") Long userId,
            @Param("status") String status,
            @Param("now") LocalDateTime now,
            @Param("cutoff") LocalDateTime cutoff
    );


    @Select("""
            SELECT sgi.id             AS itemId,
                   sgi.group_id       AS groupId,
                   sgi.word_id        AS wordId,
                   sgi.order_no       AS orderNo,
                   sgi.item_status    AS itemStatus,
                   sgi.grade          AS grade,
                   sgi.reviewed_at    AS reviewedAt,
                   dw.word            AS word,
                   dw.phonetic_uk     AS phoneticUk,
                   dw.phonetic_us     AS phoneticUs,
                   dw.core_meaning    AS coreMeaning
            FROM study_group_item sgi
            INNER JOIN dict_word dw ON dw.word_id = sgi.word_id
            WHERE sgi.group_id = #{groupId}
              AND sgi.item_status = 'PENDING'
              AND sgi.reviewed_at IS NULL
            ORDER BY sgi.order_no ASC
            LIMIT 1
            """)
    StudyGroupItemWordRow selectNextUnreviewedPendingItemWithWord(@Param("groupId") Long groupId);


    @Select("""
            SELECT sgi.word_id
            FROM study_group_item sgi
            WHERE sgi.group_id = #{groupId}
              AND sgi.item_status = 'PENDING'
              AND sgi.reviewed_at IS NULL
            ORDER BY sgi.order_no ASC
            LIMIT 1
            """)
    Long selectNextUnreviewedPendingWordIdInGroup(@Param("groupId") Long groupId);


    @Select("""
            SELECT MIN(uws.due_at)
            FROM study_group_item sgi
            INNER JOIN user_word_state uws
                    ON uws.user_id = #{userId} AND uws.word_id = sgi.word_id
            WHERE sgi.group_id = #{groupId}
              AND sgi.item_status = 'PENDING'
              AND uws.status = #{status}
              AND uws.due_at IS NOT NULL
              AND uws.due_at > #{now}
            """)
    LocalDateTime selectMinFutureDueInGroupByStatus(
            @Param("groupId") Long groupId,
            @Param("userId") Long userId,
            @Param("status") String status,
            @Param("now") LocalDateTime now
    );

    /**
     * 组内兜底：本组 PENDING 且为指定状态、due_at 最小的那条（含未到期的），用于会话内不卡住、可继续出题。
     */
    @Select("""
            SELECT sgi.id             AS itemId,
                   sgi.group_id       AS groupId,
                   sgi.word_id        AS wordId,
                   sgi.order_no       AS orderNo,
                   sgi.item_status    AS itemStatus,
                   sgi.grade          AS grade,
                   sgi.reviewed_at    AS reviewedAt,
                   dw.word            AS word,
                   dw.phonetic_uk     AS phoneticUk,
                   dw.phonetic_us     AS phoneticUs,
                   dw.core_meaning    AS coreMeaning
            FROM study_group_item sgi
            INNER JOIN user_word_state uws
                    ON uws.user_id = #{userId} AND uws.word_id = sgi.word_id
            INNER JOIN dict_word dw ON dw.word_id = sgi.word_id
            WHERE sgi.group_id = #{groupId}
              AND sgi.item_status = 'PENDING'
              AND uws.status = #{status}
              AND uws.due_at IS NOT NULL
            ORDER BY uws.due_at ASC, sgi.order_no ASC
            LIMIT 1
            """)
    StudyGroupItemWordRow selectSoonestPendingItemInGroupByStatus(
            @Param("groupId") Long groupId,
            @Param("userId") Long userId,
            @Param("status") String status
    );

    @Select("""
            SELECT sgi.word_id
            FROM study_group_item sgi
            INNER JOIN user_word_state uws
                    ON uws.user_id = #{userId} AND uws.word_id = sgi.word_id
            WHERE sgi.group_id = #{groupId}
              AND sgi.item_status = 'PENDING'
              AND uws.status = #{status}
              AND uws.due_at IS NOT NULL
            ORDER BY uws.due_at ASC, sgi.order_no ASC
            LIMIT 1
            """)
    Long selectSoonestPendingWordIdInGroupByStatus(
            @Param("groupId") Long groupId,
            @Param("userId") Long userId,
            @Param("status") String status
    );

    /** 查找包含指定单词且状态为 IN_PROGRESS 的批次 ID（用于评分时定位组） */
    @Select("""
            SELECT g.id
            FROM study_group g
            INNER JOIN study_group_item i ON g.id = i.group_id AND i.user_id = g.user_id
            WHERE g.user_id = #{userId}
              AND g.status = 'IN_PROGRESS'
              AND i.word_id = #{wordId}
            LIMIT 1
            """)
    Long selectActiveGroupIdContainingWord(@Param("userId") Long userId,
                                           @Param("wordId") Long wordId);

    @Select("""
            SELECT COUNT(1)
            FROM dict_word dw
            LEFT JOIN user_word_state uws
                   ON uws.user_id = #{userId} AND uws.word_id = dw.word_id
            WHERE dw.wordbook_id = #{wordbookId}
              AND (uws.id IS NULL OR uws.status = 'NEW')
            """)
    int countNewAvailableWords(@Param("userId") Long userId,
                               @Param("wordbookId") Long wordbookId);


    @Select("""
            SELECT MIN(uws.due_at)
            FROM user_word_state uws
            JOIN dict_word dw ON dw.word_id = uws.word_id
            WHERE uws.user_id = #{userId}
              AND dw.wordbook_id = #{wordbookId}
              AND uws.due_at IS NOT NULL
              AND uws.due_at > #{nowLocal}
              AND uws.status IN ('LEARNING','RELEARNING','REVIEW')
            """)
    LocalDateTime selectNextDueAt(@Param("userId") Long userId,
                                  @Param("wordbookId") Long wordbookId,
                                  @Param("nowLocal") LocalDateTime nowLocal);


    @Select("""
            SELECT MIN(uws.due_at)
            FROM study_group_item sgi
            JOIN user_word_state uws
              ON uws.user_id = sgi.user_id
             AND uws.word_id = sgi.word_id
            WHERE sgi.group_id = #{groupId}
              AND sgi.item_status = 'PENDING'
              AND uws.due_at IS NOT NULL
              AND uws.due_at > #{now}
              AND uws.status IN ('LEARNING','RELEARNING')
            """)
    LocalDateTime selectNextGroupItemDueAt(@Param("groupId") Long groupId,
                                          @Param("now") LocalDateTime now);

}
