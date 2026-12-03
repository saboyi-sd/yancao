-- 膨化烟丝库存增加班别字段，并将唯一范围调整为日期、班次、班别。
-- 执行目标：yancao

SET NAMES utf8mb4;

ALTER TABLE `tobacco_inventory`
    ADD COLUMN `class_id` BIGINT DEFAULT NULL COMMENT '班组ID' AFTER `shift`,
    ADD COLUMN `class_name` VARCHAR(30) DEFAULT NULL COMMENT '班组名称快照' AFTER `class_id`;

ALTER TABLE `tobacco_inventory`
    DROP INDEX `uk_date_shift`,
    ADD UNIQUE KEY `uk_tobacco_date_shift_class` (`date`, `shift`, `class_id`),
    ADD KEY `idx_tobacco_class_date` (`class_id`, `date`);

ALTER TABLE `tobacco_inventory`
    ADD CONSTRAINT `fk_tobacco_inventory_class`
        FOREIGN KEY (`class_id`) REFERENCES `t_org` (`id`)
        ON DELETE RESTRICT ON UPDATE CASCADE;
