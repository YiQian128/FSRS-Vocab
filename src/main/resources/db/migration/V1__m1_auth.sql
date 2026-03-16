-- V1__m1_auth.sql
-- 初始化认证与用户设置相关表结构。

CREATE TABLE sys_user (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    email VARCHAR(255) NOT NULL,
    nickname VARCHAR(50) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    email_verified TINYINT NOT NULL DEFAULT 0 COMMENT '邮箱是否已验证',
    nickname_changed_at DATETIME NULL COMMENT '昵称最后修改时间',
    password_version INT NOT NULL DEFAULT 1 COMMENT '密码版本号，用于令牌失效控制',
    status TINYINT NOT NULL DEFAULT 1 COMMENT '用户状态：1=正常，2=禁用',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_user_email (email),
    UNIQUE KEY uk_user_nickname (nickname)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户主体表';

CREATE TABLE sys_email_code (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    email VARCHAR(255) NOT NULL,
    purpose VARCHAR(20) NOT NULL COMMENT '用途：REGISTER/RESET_PWD/CHANGE_PWD/CHANGE_EMAIL',
    code_hash VARCHAR(255) NOT NULL COMMENT '验证码哈希值',
    salt VARCHAR(50) NOT NULL COMMENT '哈希盐值',
    expires_at DATETIME NOT NULL COMMENT '过期时间',
    used_at DATETIME NULL COMMENT '使用时间',
    request_ip VARCHAR(64) NULL COMMENT '请求 IP',
    request_ua VARCHAR(255) NULL COMMENT '请求 User-Agent',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_email_purpose_created (email, purpose, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='邮箱验证码表';

CREATE TABLE user_settings (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    current_wordbook_id BIGINT NOT NULL DEFAULT 1 COMMENT '当前词书 ID',
    group_size INT NOT NULL DEFAULT 20 COMMENT '每批学习单词数量',
    voice_preference VARCHAR(10) NOT NULL DEFAULT 'US' COMMENT '发音偏好：US/UK',
    auto_play_audio TINYINT NOT NULL DEFAULT 0 COMMENT '学习页是否自动播放发音',
    learn_mode VARCHAR(10) NOT NULL DEFAULT 'CARD' COMMENT '学习模式：CARD/A4/LIST',
    list_page_size INT NOT NULL DEFAULT 50 COMMENT '列表每页显示数量',
    list_default_view VARCHAR(8) NOT NULL DEFAULT 'ALL' COMMENT '列表默认视图：ALL/NEW/LEARNING/REVIEW',
    list_hide_word_default TINYINT NOT NULL DEFAULT 0 COMMENT '列表默认隐藏单词',
    list_hide_meaning_default TINYINT NOT NULL DEFAULT 0 COMMENT '列表默认隐藏释义',
    allow_skip_review TINYINT NOT NULL DEFAULT 0 COMMENT '是否允许跳过复习',
    learn_ahead_minutes INT NOT NULL DEFAULT 20 COMMENT '提前学习窗口（分钟）',
    timezone_id VARCHAR(64) NOT NULL DEFAULT 'Asia/Shanghai' COMMENT '用户时区（IANA）',
    day_start_hour INT NOT NULL DEFAULT 4 COMMENT '业务日开始小时（0-12）',
    a4_display_mode VARCHAR(16) NOT NULL DEFAULT 'STEP' COMMENT 'A4 显示模式：STEP/FULL',
    a4_popup_seconds INT NOT NULL DEFAULT 3 COMMENT 'A4 弹窗显示秒数',
    fsrs_enabled TINYINT NOT NULL DEFAULT 1 COMMENT '是否启用 FSRS',
    fsrs_desired_retention DECIMAL(4,2) NOT NULL DEFAULT 0.90 COMMENT 'FSRS 目标保留率',
    fsrs_max_interval_days INT NOT NULL DEFAULT 3650 COMMENT 'FSRS 最大间隔天数',
    fsrs_fuzz_enabled TINYINT NOT NULL DEFAULT 1 COMMENT 'FSRS 是否启用模糊化',
    learning_steps VARCHAR(64) NOT NULL DEFAULT '10m,30m' COMMENT '学习步长',
    relearning_steps VARCHAR(64) NOT NULL DEFAULT '10m' COMMENT '重新学习步长',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_settings_user (user_id),
    CONSTRAINT fk_settings_user FOREIGN KEY (user_id) REFERENCES sys_user(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户设置表';
