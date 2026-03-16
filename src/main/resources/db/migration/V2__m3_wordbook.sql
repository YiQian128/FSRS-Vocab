-- V2__m3_wordbook.sql
-- 初始化词书、词典单词和用户单词状态表。

CREATE TABLE wordbook (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    code VARCHAR(64) NOT NULL COMMENT '词书代码',
    name VARCHAR(128) NOT NULL COMMENT '词书名称',
    level VARCHAR(32) NULL COMMENT '词书级别',
    description VARCHAR(255) NULL COMMENT '词书描述',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_wordbook_code (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='词书表';

CREATE TABLE dict_word (
    word_id BIGINT PRIMARY KEY AUTO_INCREMENT,
    wordbook_id BIGINT NOT NULL COMMENT '所属词书 ID',
    seq_no INT NOT NULL COMMENT '词书内序号',
    word VARCHAR(128) NOT NULL COMMENT '单词',
    level VARCHAR(32) NULL COMMENT '单词级别',
    phonetic_uk VARCHAR(128) NULL COMMENT '英式音标',
    phonetic_us VARCHAR(128) NULL COMMENT '美式音标',
    audio_uk VARCHAR(512) NULL COMMENT '英式发音 URL',
    audio_us VARCHAR(512) NULL COMMENT '美式发音 URL',
    core_meaning TEXT NULL COMMENT '核心释义',
    exam_meaning MEDIUMTEXT NULL COMMENT '考试释义',
    full_meaning MEDIUMTEXT NULL COMMENT '完整释义',
    morpheme TEXT NULL COMMENT '词素分析',
    etymology_story MEDIUMTEXT NULL COMMENT '词源故事',
    exam_frequency VARCHAR(64) NULL COMMENT '考试频率',
    exam_examples MEDIUMTEXT NULL COMMENT '考试例句',
    extra_examples MEDIUMTEXT NULL COMMENT '额外例句',
    inflections TEXT NULL COMMENT '词形变化',
    deriv_syn_ant MEDIUMTEXT NULL COMMENT '派生词、同义词、反义词',
    collocations MEDIUMTEXT NULL COMMENT '搭配',
    exam_context_data TEXT NULL COMMENT '考试上下文 JSON',
    exam_inflection_data TEXT NULL COMMENT '考试词形 JSON',
    exam_collocation_data TEXT NULL COMMENT '考试搭配 JSON',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_dict_wordbook_word (wordbook_id, word),
    INDEX idx_dict_wordbook_seq (wordbook_id, seq_no),
    CONSTRAINT fk_dict_wordbook FOREIGN KEY (wordbook_id) REFERENCES wordbook(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='词典单词表';

CREATE TABLE user_word_state (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    word_id BIGINT NOT NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'NEW' COMMENT '单词状态：NEW/LEARNING/REVIEW/RELEARNING',
    note MEDIUMTEXT NULL COMMENT '用户笔记',
    fsrs_state TEXT NULL COMMENT 'FSRS 状态 JSON',
    due_at DATETIME NULL COMMENT '下次复习时间',
    last_grade TINYINT NULL COMMENT '最后评分（1-4）',
    last_reviewed_at DATETIME NULL COMMENT '最后复习时间',
    learned_at DATETIME NULL COMMENT '首次学会时间',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_user_word (user_id, word_id),
    INDEX idx_user_word_status_due (user_id, status, due_at),
    INDEX idx_user_word_user_status (user_id, status),
    INDEX idx_user_word_user (user_id),
    INDEX idx_user_word_word (word_id),
    CONSTRAINT fk_user_word_user FOREIGN KEY (user_id) REFERENCES sys_user(id),
    CONSTRAINT fk_user_word_word FOREIGN KEY (word_id) REFERENCES dict_word(word_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户单词状态表';

ALTER TABLE user_settings
    ADD CONSTRAINT fk_settings_wordbook FOREIGN KEY (current_wordbook_id) REFERENCES wordbook(id);
