package com.zkx.fsrsvocab.modules.words.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.zkx.fsrsvocab.modules.words.entity.UserWordState;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Param;

import java.util.List;
/**
 * UserWordStateMapper：words 模块的 MyBatis-Plus Mapper。
 * <p>
 * 用于访问数据库表与执行自定义 SQL；复杂业务更新应由 Service 统一封装。
 * <p>源码位置：`src/main/java/com/zkx/fsrsvocab/modules/words/mapper/UserWordStateMapper.java`
 */


@Mapper
public interface UserWordStateMapper extends BaseMapper<UserWordState> {
    @Select("SELECT * FROM user_word_state WHERE user_id = #{userId} AND word_id = #{wordId} LIMIT 1 FOR UPDATE")
    UserWordState selectForUpdate(@Param("userId") Long userId, @Param("wordId") Long wordId);


    @Insert({
            "<script>",
            "INSERT IGNORE INTO user_word_state (user_id, word_id, status)",
            "VALUES",
            "<foreach collection='wordIds' item='wid' separator=','>",
            "(#{userId}, #{wid}, 'NEW')",
            "</foreach>",
            "</script>"
    })
    int insertIgnoreNewStates(@Param("userId") Long userId, @Param("wordIds") List<Long> wordIds);

}
