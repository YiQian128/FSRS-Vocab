package com.zkx.fsrsvocab.modules.backup.controller;

import com.zkx.fsrsvocab.common.api.ApiResponse;
import com.zkx.fsrsvocab.config.security.jwt.JwtUserPrincipal;
import com.zkx.fsrsvocab.modules.backup.dto.UserBackupImportResp;
import com.zkx.fsrsvocab.modules.backup.dto.UserBackupPayload;
import com.zkx.fsrsvocab.modules.backup.service.UserBackupService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "user-backup", description = "用户数据备份")
@RestController
@RequestMapping("/api/backup")
@RequiredArgsConstructor
public class UserBackupController {

    private final UserBackupService userBackupService;

    @Operation(summary = "导出当前用户数据备份（JWT）", description = "导出当前登录用户的完整学习数据快照（流式传输 + GZIP 压缩）。\n" +
            "**响应头**: `Content-Encoding: gzip`")
    @GetMapping("/export")
    public void exportBackup(@AuthenticationPrincipal JwtUserPrincipal principal,
            jakarta.servlet.http.HttpServletResponse response) throws java.io.IOException {
        response.setContentType("application/json");
        response.setHeader("Content-Disposition",
                "attachment; filename=\"backup_" + principal.getUserId() + ".json.gz\"");
        response.setHeader("Content-Encoding", "gzip");

        try (java.util.zip.GZIPOutputStream gzip = new java.util.zip.GZIPOutputStream(response.getOutputStream())) {
            userBackupService.exportBackup(principal.getUserId(), gzip);
        }
    }

    @Operation(summary = "导入用户数据备份（JWT）", description = "将备份数据导入当前账号，并覆盖已有学习数据。\n\n" +
            "**导入行为**:\n" +
            "- 先清空当前账号的学习数据，再写入备份数据\n" +
            "- settings 存在则更新用户设置\n" +
            "- 导入过程在事务中执行，失败会回滚\n\n" +
            "**权限要求**: 需要 JWT 认证")
    @PostMapping("/import")
    public ApiResponse<UserBackupImportResp> importBackup(
            @AuthenticationPrincipal JwtUserPrincipal principal,
            @RequestBody @Valid UserBackupPayload payload) {
        return ApiResponse.ok(userBackupService.importBackup(principal.getUserId(), payload));
    }
}
