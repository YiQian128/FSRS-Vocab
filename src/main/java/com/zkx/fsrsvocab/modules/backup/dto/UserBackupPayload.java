package com.zkx.fsrsvocab.modules.backup.dto;

import com.zkx.fsrsvocab.modules.auth.entity.UserSettings;
import com.zkx.fsrsvocab.modules.study.entity.ReviewLog;
import com.zkx.fsrsvocab.modules.study.entity.StudyGroup;
import com.zkx.fsrsvocab.modules.study.entity.StudyGroupItem;
import com.zkx.fsrsvocab.modules.study.entity.UserDailyStats;
import com.zkx.fsrsvocab.modules.words.entity.UserWordState;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.Instant;
import java.util.List;

@Data
public class UserBackupPayload {

    @Schema(description = "备份元信息")
    private BackupMeta meta;

    @Schema(description = "备份数据主体")
    private BackupData data;

    @Data
    public static class BackupMeta {

        @Schema(description = "备份版本号")
        private String version;

        @Schema(description = "导出时间")
        private Instant exportedAt;

        @Schema(description = "用户ID")
        private Long userId;

        @Schema(description = "邮箱")
        private String email;

        @Schema(description = "昵称")
        private String nickname;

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

        @Schema(description = "数据校验和(SHA-256)")
        private String checksum;
    }

    @Data
    public static class BackupData {

        @Schema(description = "用户设置快照")
        private UserSettings settings;

        @Schema(description = "用户单词学习状态")
        private List<UserWordState> wordStates;

        @Schema(description = "学习批次")
        private List<StudyGroup> studyGroups;

        @Schema(description = "学习批次条目")
        private List<StudyGroupItem> studyGroupItems;

        @Schema(description = "复习日志")
        private List<ReviewLog> reviewLogs;

        @Schema(description = "每日统计")
        private List<UserDailyStats> dailyStats;
    }
}
