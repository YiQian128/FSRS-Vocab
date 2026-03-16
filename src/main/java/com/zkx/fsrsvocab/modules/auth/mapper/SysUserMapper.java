package com.zkx.fsrsvocab.modules.auth.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.zkx.fsrsvocab.modules.auth.entity.SysUser;
import org.apache.ibatis.annotations.Mapper;
/**
 * SysUserMapper：auth 模块的 MyBatis-Plus Mapper。
 * <p>
 * 用于访问数据库表与执行自定义 SQL；复杂业务更新应由 Service 统一封装。
 * <p>源码位置：`src/main/java/com/zkx/fsrsvocab/modules/auth/mapper/SysUserMapper.java`
 */


@Mapper
public interface SysUserMapper extends BaseMapper<SysUser> {
}
