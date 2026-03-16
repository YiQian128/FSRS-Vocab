package com.zkx.fsrsvocab.modules.study.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.zkx.fsrsvocab.modules.study.entity.UserDailyStats;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.util.List;

/**
 * UserDailyStatsMapper：study 模块的 MyBatis-Plus Mapper。
 * <p>
 * 用于访问数据库表与执行自定义 SQL；复杂业务更新应由 Service 统一封装。
 * <p>
 * 源码位置：`src/main/java/com/zkx/fsrsvocab/modules/study/mapper/UserDailyStatsMapper.java`
 */

@Mapper
public interface UserDailyStatsMapper extends BaseMapper<UserDailyStats> {

    @Insert("""
            INSERT INTO user_daily_stats (
                user_id, stat_date,
                new_done, review_done,
                again_count, hard_count, good_count, easy_count
            ) VALUES (
                #{userId}, #{statDate},
                #{newDoneInc}, #{reviewDoneInc},
                #{againInc}, #{hardInc}, #{goodInc}, #{easyInc}
            )
            ON DUPLICATE KEY UPDATE
                new_done = new_done + #{newDoneInc},
                review_done = review_done + #{reviewDoneInc},
                again_count = again_count + #{againInc},
                hard_count = hard_count + #{hardInc},
                good_count = good_count + #{goodInc},
                easy_count = easy_count + #{easyInc}
            """)
    int upsertDailyStatsIncrement(
            @Param("userId") Long userId,
            @Param("statDate") LocalDate statDate,
            @Param("newDoneInc") int newDoneInc,
            @Param("reviewDoneInc") int reviewDoneInc,
            @Param("againInc") int againInc,
            @Param("hardInc") int hardInc,
            @Param("goodInc") int goodInc,
            @Param("easyInc") int easyInc);

    @Select("""
            SELECT
                stat_date AS statDate,
                new_done AS newDone,
                review_done AS reviewDone,
                again_count AS againCount,
                hard_count AS hardCount,
                good_count AS goodCount,
                easy_count AS easyCount
            FROM user_daily_stats
            WHERE user_id = #{userId}
              AND stat_date = #{statDate}
            """)
    com.zkx.fsrsvocab.modules.study.dto.TodayStatsResp selectTodayStats(
            @Param("userId") Long userId,
            @Param("statDate") LocalDate statDate);

    @Select("""
            SELECT
                stat_date AS statDate,
                new_done AS newDone,
                review_done AS reviewDone
            FROM user_daily_stats
            WHERE user_id = #{userId}
              AND stat_date BETWEEN #{startDate} AND #{endDate}
            ORDER BY stat_date ASC
            """)
    List<com.zkx.fsrsvocab.modules.study.dto.HeatmapPointResp> selectHeatmapRange(
            @Param("userId") Long userId,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate);

    @Select("SELECT MIN(stat_date) FROM user_daily_stats WHERE user_id = #{userId}")
    LocalDate selectMinDate(@Param("userId") Long userId);

}
