-- V3__m4_study.sql
-- 初始化学习批次、批次条目、复习日志和每日统计表。

CREATE TABLE study_group (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    wordbook_id BIGINT NOT NULL,
    group_type VARCHAR(16) NOT NULL COMMENT '批次类型：NEW/REVIEW',
    group_size INT NOT NULL COMMENT '批次大小',
    status VARCHAR(16) NOT NULL DEFAULT 'IN_PROGRESS' COMMENT '批次状态：IN_PROGRESS/FINISHED/ABORTED',
    active_flag TINYINT GENERATED ALWAYS AS (CASE WHEN status = 'IN_PROGRESS' THEN 1 ELSE NULL END) STORED,
    total_count INT NOT NULL DEFAULT 0 COMMENT '总单词数',
    done_count INT NOT NULL DEFAULT 0 COMMENT '已完成数量',
    started_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '开始时间',
    finished_at DATETIME NULL COMMENT '完成时间',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_group_user_status (user_id, status, started_at),
    UNIQUE KEY uk_group_user_active (user_id, active_flag),
    CONSTRAINT fk_group_user FOREIGN KEY (user_id) REFERENCES sys_user(id),
    CONSTRAINT fk_group_wordbook FOREIGN KEY (wordbook_id) REFERENCES wordbook(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='学习批次表';

CREATE TABLE study_group_item (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    group_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    word_id BIGINT NOT NULL,
    order_no INT NOT NULL COMMENT '批次内序号',
    item_status VARCHAR(16) NOT NULL DEFAULT 'PENDING' COMMENT '条目状态：PENDING/DONE',
    grade TINYINT NULL COMMENT '评分（1-4）',
    reviewed_at DATETIME NULL COMMENT '复习时间',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_group_word (group_id, word_id),
    INDEX idx_group_item_status_order (group_id, item_status, order_no),
    INDEX idx_group_item_status_reviewed_order (group_id, item_status, reviewed_at, order_no),
    CONSTRAINT fk_item_group FOREIGN KEY (group_id) REFERENCES study_group(id),
    CONSTRAINT fk_item_user FOREIGN KEY (user_id) REFERENCES sys_user(id),
    CONSTRAINT fk_item_word FOREIGN KEY (word_id) REFERENCES dict_word(word_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='学习批次条目表';

CREATE TABLE review_log (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    word_id BIGINT NOT NULL,
    group_id BIGINT NULL COMMENT '所属批次 ID',
    request_id VARCHAR(64) NOT NULL COMMENT '请求 ID',
    rating TINYINT NOT NULL COMMENT '评分（1-4）',
    reviewed_at DATETIME NOT NULL COMMENT '复习时间',
    due_at_utc DATETIME NULL COMMENT '下次复习时间（UTC）',
    prev_status VARCHAR(16) NULL COMMENT '复习前状态',
    next_status VARCHAR(16) NULL COMMENT '复习后状态',
    card_json MEDIUMTEXT NULL COMMENT 'FSRS 卡片 JSON',
    review_log_json MEDIUMTEXT NULL COMMENT 'FSRS 复习日志 JSON',
    response_json MEDIUMTEXT NULL COMMENT '幂等回放响应 JSON',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_review_user_word_time (user_id, word_id, reviewed_at),
    UNIQUE KEY uk_review_user_request (user_id, request_id),
    CONSTRAINT fk_review_user FOREIGN KEY (user_id) REFERENCES sys_user(id),
    CONSTRAINT fk_review_word FOREIGN KEY (word_id) REFERENCES dict_word(word_id),
    CONSTRAINT fk_review_group FOREIGN KEY (group_id) REFERENCES study_group(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='复习日志表';

CREATE TABLE user_daily_stats (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    stat_date DATE NOT NULL COMMENT '统计日期',
    new_done INT NOT NULL DEFAULT 0 COMMENT '新学完成数',
    review_done INT NOT NULL DEFAULT 0 COMMENT '复习完成数',
    again_count INT NOT NULL DEFAULT 0 COMMENT 'Again 次数',
    hard_count INT NOT NULL DEFAULT 0 COMMENT 'Hard 次数',
    good_count INT NOT NULL DEFAULT 0 COMMENT 'Good 次数',
    easy_count INT NOT NULL DEFAULT 0 COMMENT 'Easy 次数',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_user_date (user_id, stat_date),
    CONSTRAINT fk_stats_user FOREIGN KEY (user_id) REFERENCES sys_user(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户每日统计表';
