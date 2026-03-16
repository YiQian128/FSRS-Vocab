package com.zkx.fsrsvocab.modules.backup.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserBackupImportResp {

    @Schema(description = "导入完成时间")
    private Instant importedAt;

    @Schema(description = "是否应用了备份中的设置")
    private Boolean settingsApplied;

    @Schema(description = "单词状态数量")
    private Integer wordStateCount;

    @Schema(description = "学习批次数量")
    private Integer studyGroupCount;

    @Schema(description = "学习批次条目数量")
    private Integer studyGroupItemCount;

    @Schema(description = "复习日志数量")
    private Integer reviewLogCount;

    @Schema(description = "每日统计数量")
    private Integer dailyStatsCount;
}
