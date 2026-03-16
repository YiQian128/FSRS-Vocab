package com.zkx.fsrsvocab.modules.study.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.zkx.fsrsvocab.modules.study.entity.StudyGroupItem;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
/**
 * StudyGroupItemMapper：study 模块的 MyBatis-Plus Mapper。
 * <p>
 * 用于访问数据库表与执行自定义 SQL；复杂业务更新应由 Service 统一封装。
 * <p>源码位置：`src/main/java/com/zkx/fsrsvocab/modules/study/mapper/StudyGroupItemMapper.java`
 */


@Mapper
public interface StudyGroupItemMapper extends BaseMapper<StudyGroupItem> {

    /**
     * S4-R1: 批量插入不保证回填 item.id，本项目当前不依赖 item.id；
     * 若未来依赖需改为 useGeneratedKeys 或插入后回查。
     */

    @Insert({"<script>",
            "INSERT INTO study_group_item (group_id, user_id, word_id, order_no, item_status, created_at, updated_at) VALUES " ,
            "<foreach collection='items' item='it' separator=','>",
            "(#{it.groupId}, #{it.userId}, #{it.wordId}, #{it.orderNo}, #{it.itemStatus}, #{it.createdAt}, #{it.updatedAt})",
            "</foreach>",
            "</script>"})
    int insertBatch(@Param("items") List<StudyGroupItem> items);

    /**
     * 统计指定组内状态为 PENDING 的条目数，用于判断组是否可结束。
     */
    @Select("SELECT COUNT(1) FROM study_group_item WHERE group_id = #{groupId} AND item_status = 'PENDING'")
    int countPendingByGroupId(@Param("groupId") Long groupId);

}
