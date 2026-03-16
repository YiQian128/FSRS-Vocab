-- V4__study_group_per_type_active.sql
-- 允许每个用户同时拥有一个进行中的新词批次和一个进行中的复习批次。

ALTER TABLE study_group
    DROP INDEX uk_group_user_active,
    ADD UNIQUE KEY uk_group_user_type_active (user_id, group_type, active_flag);
