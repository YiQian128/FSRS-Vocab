package com.zkx.fsrsvocab.modules.auth.service;

import com.zkx.fsrsvocab.modules.auth.dto.UpdateUserSettingsReq;
import com.zkx.fsrsvocab.modules.auth.entity.UserSettings;
import com.zkx.fsrsvocab.modules.auth.dto.UserSettingsResp;

/**
 * UserSettingsService：用户设置服务接口
 * <p>
 * 负责用户设置的读取、更新和初始化
 */
public interface UserSettingsService {

    UserSettingsResp get(Long userId);

    UserSettingsResp update(Long userId, UpdateUserSettingsReq req);

    UserSettings getOrCreateEntity(Long userId);
}
