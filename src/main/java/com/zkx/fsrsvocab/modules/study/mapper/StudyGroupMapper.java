package com.zkx.fsrsvocab.modules.study.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.zkx.fsrsvocab.modules.study.entity.StudyGroup;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;

/**
 * StudyGroupMapper：study 模块的 MyBatis-Plus Mapper。
 * <p>
 * 用于访问数据库表与执行自定义 SQL；复杂业务更新应由 Service 统一封装。
 * <p>源码位置：`src/main/java/com/zkx/fsrsvocab/modules/study/mapper/StudyGroupMapper.java`
 */
@Mapper
public interface StudyGroupMapper extends BaseMapper<StudyGroup> {

    /**
     * 显式更新批次的完成进度与状态，确保提交后 STUDY_SYNC 能正确看到 FINISHED。
     * 用于评分后组完成时持久化 done_count/status/finished_at。
     */
    @Update("UPDATE study_group SET done_count = #{doneCount}, status = #{status}, finished_at = #{finishedAt}, updated_at = #{updatedAt} WHERE id = #{id}")
    int updateCompletion(@Param("id") Long id,
                        @Param("doneCount") int doneCount,
                        @Param("status") String status,
                        @Param("finishedAt") LocalDateTime finishedAt,
                        @Param("updatedAt") LocalDateTime updatedAt);
}
