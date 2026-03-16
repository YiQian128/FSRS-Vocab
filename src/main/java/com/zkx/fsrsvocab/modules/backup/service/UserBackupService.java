package com.zkx.fsrsvocab.modules.backup.service;

import com.zkx.fsrsvocab.modules.backup.dto.UserBackupImportResp;
import com.zkx.fsrsvocab.modules.backup.dto.UserBackupPayload;

/**
 * 用户数据备份服务接口
 */
public interface UserBackupService {

    /**
     * 导出当前用户的完整数据备份
     *
     * @param userId 用户ID
     * @return 备份数据
     */
    void exportBackup(Long userId, java.io.OutputStream outputStream);

    /**
     * 导入并覆盖当前用户的数据（全量恢复）
     *
     * @param userId  用户ID
     * @param payload 备份数据
     * @return 导入结果
     */
    UserBackupImportResp importBackup(Long userId, UserBackupPayload payload);
}
