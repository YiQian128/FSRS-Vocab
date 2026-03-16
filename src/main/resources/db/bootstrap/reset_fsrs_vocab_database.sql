-- 重建本地 MySQL 数据库（默认库名：fsrs_vocab）。
-- 执行前请确认当前实例中没有需要保留的数据。

DROP DATABASE IF EXISTS fsrs_vocab;
CREATE DATABASE fsrs_vocab
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_0900_ai_ci;

USE fsrs_vocab;
