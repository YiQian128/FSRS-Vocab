package com.zkx.fsrsvocab.modules.auth.service;

import com.zkx.fsrsvocab.modules.auth.dto.AuthTokenResp;
import com.zkx.fsrsvocab.modules.auth.dto.ChangeEmailReq;
import com.zkx.fsrsvocab.modules.auth.dto.ChangeNicknameReq;
import com.zkx.fsrsvocab.modules.auth.dto.ChangePasswordReq;
import com.zkx.fsrsvocab.modules.auth.dto.LoginReq;
import com.zkx.fsrsvocab.modules.auth.dto.RegisterReq;
import com.zkx.fsrsvocab.modules.auth.dto.ResetPwdReq;
import com.zkx.fsrsvocab.modules.auth.dto.UserProfileResp;
/**
 * 认证服务接口
 * <p>
 * 提供用户注册、登录、密码重置和个人信息查询等核心认证功能
 */
public interface AuthService {

    /**
     * 用户注册
     * <p>
     * 验证邮箱验证码后创建新用户账号,并初始化用户设置
     *
     * @param req 注册请求,包含邮箱、昵称、密码和验证码
     * @return 包含JWT令牌和用户信息的认证响应
     */
    AuthTokenResp register(RegisterReq req);

    /**
     * 用户登录
     * <p>
     * 支持使用邮箱或昵称登录,验证密码后签发JWT令牌
     *
     * @param req 登录请求,包含账号(邮箱或昵称)和密码
     * @return 包含JWT令牌和用户信息的认证响应
     */
    AuthTokenResp login(LoginReq req);

    /**
     * 重置密码
     * <p>
     * 验证邮箱验证码后更新用户密码
     *
     * @param req 重置密码请求,包含邮箱、新密码和验证码
     * @return 操作结果
     */
    String resetPassword(ResetPwdReq req);

    AuthTokenResp changeNickname(Long userId, ChangeNicknameReq req);

    AuthTokenResp changePassword(Long userId, ChangePasswordReq req);

    AuthTokenResp changeEmail(Long userId, ChangeEmailReq req);

    /**
     * 获取用户个人信息
     *
     * @param userId 用户ID
     * @return 用户基本信息
     */
    UserProfileResp me(Long userId);
}
