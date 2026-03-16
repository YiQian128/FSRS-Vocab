package com.zkx.fsrsvocab.modules.study.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.zkx.fsrsvocab.modules.study.entity.ReviewLog;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;
/**
 * ReviewLogMapper：study 模块的 MyBatis-Plus Mapper。
 * <p>
 * 用于访问数据库表与执行自定义 SQL；复杂业务更新应由 Service 统一封装。
 * <p>源码位置：`src/main/java/com/zkx/fsrsvocab/modules/study/mapper/ReviewLogMapper.java`
 */


@Mapper
public interface ReviewLogMapper extends BaseMapper<ReviewLog> {

    /**
     * S3-hardening: self-heal response_json without accidentally overwriting other fields via updateById.
     */
    @Update("UPDATE review_log SET response_json = #{responseJson}, updated_at = #{updatedAt} WHERE id = #{id}")
    int updateResponseJsonAndUpdatedAt(@Param("id") Long id,
                                      @Param("responseJson") String responseJson,
                                      @Param("updatedAt") LocalDateTime updatedAt);
}

