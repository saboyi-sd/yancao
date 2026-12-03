-- 箱皮结算数据完整性修正
-- 执行目标：yancao

SET NAMES utf8mb4;

-- 记录日期只保留业务日期，避免同一天不同时间被当成不同记录。
ALTER TABLE `daily_shift_record`
    MODIFY COLUMN `record_date` DATE NOT NULL;

-- 同一天、同一班组只允许一条结算记录。
ALTER TABLE `daily_shift_record`
    ADD UNIQUE KEY `uk_box_record_date_class` (`record_date`, `classes`);

-- 明细必须挂靠有效主记录，并随主记录一并删除。
ALTER TABLE `usage_detail`
    MODIFY COLUMN `record_id` BIGINT NOT NULL,
    ADD KEY `idx_usage_detail_record_type` (`record_id`, `material_type`),
    ADD CONSTRAINT `fk_usage_detail_record`
        FOREIGN KEY (`record_id`) REFERENCES `daily_shift_record` (`id`)
        ON DELETE CASCADE ON UPDATE CASCADE;
