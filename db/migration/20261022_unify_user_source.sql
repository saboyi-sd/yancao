-- 统一人员主数据：t_user + t_org + t_user_org
-- 执行前会保留 user_info、t_user、t_user_org、t_user_post 的快照。

SET NAMES utf8mb4;

DROP TABLE IF EXISTS `bak_user_info_20261022`;
CREATE TABLE `bak_user_info_20261022` LIKE `user_info`;
INSERT INTO `bak_user_info_20261022` SELECT * FROM `user_info`;

DROP TABLE IF EXISTS `bak_t_user_20261022`;
CREATE TABLE `bak_t_user_20261022` LIKE `t_user`;
INSERT INTO `bak_t_user_20261022` SELECT * FROM `t_user`;

DROP TABLE IF EXISTS `bak_t_user_org_20261022`;
CREATE TABLE `bak_t_user_org_20261022` LIKE `t_user_org`;
INSERT INTO `bak_t_user_org_20261022` SELECT * FROM `t_user_org`;

DROP TABLE IF EXISTS `bak_t_user_post_20261022`;
CREATE TABLE `bak_t_user_post_20261022` LIKE `t_user_post`;
INSERT INTO `bak_t_user_post_20261022` SELECT * FROM `t_user_post`;

-- 统一班组名称。
UPDATE `t_org` SET `org_name` = '电工班' WHERE `id` = 5 AND `org_type` = 'class';
UPDATE `t_org` SET `org_name` = '维修班' WHERE `id` = 6 AND `org_type` = 'class';

-- t_user 增加系统权限角色，不再用“电工/维修”充当权限角色。
ALTER TABLE `t_user`
    ADD COLUMN `role` varchar(20) NOT NULL DEFAULT 'USER' COMMENT '系统角色：ADMIN/USER' AFTER `password`;

-- 旧表人员映射：优先按手机号或“相同ID+姓名”匹配，冲突ID分配新ID。
DROP TEMPORARY TABLE IF EXISTS `tmp_user_map`;
CREATE TEMPORARY TABLE `tmp_user_map` AS
SELECT
    legacy.`id` AS `legacy_id`,
    COALESCE(
        (
            SELECT existing_user.`id`
            FROM `t_user` existing_user
            WHERE (
                    legacy.`phone` IS NOT NULL
                    AND legacy.`phone` <> ''
                    AND existing_user.`phone` = legacy.`phone`
                )
               OR (
                    existing_user.`id` = legacy.`id`
                    AND existing_user.`username` = legacy.`username`
                )
            ORDER BY
                CASE WHEN existing_user.`phone` = legacy.`phone` THEN 0 ELSE 1 END,
                existing_user.`id`
            LIMIT 1
        ),
        CASE
            WHEN NOT EXISTS(
                SELECT 1 FROM `t_user` existing_user WHERE existing_user.`id` = legacy.`id`
            ) THEN legacy.`id`
            ELSE NULL
        END
    ) AS `new_id`
FROM `user_info` legacy;

DROP TEMPORARY TABLE IF EXISTS `tmp_user_generated_ids`;
SET @next_user_id = GREATEST(
    (SELECT COALESCE(MAX(`id`), 0) FROM `t_user`),
    (SELECT COALESCE(MAX(`new_id`), 0) FROM `tmp_user_map` WHERE `new_id` IS NOT NULL)
);
CREATE TEMPORARY TABLE `tmp_user_generated_ids` AS
SELECT
    `legacy_id`,
    (@next_user_id := @next_user_id + 1) AS `generated_id`
FROM `tmp_user_map`
WHERE `new_id` IS NULL
ORDER BY `legacy_id`;

UPDATE `tmp_user_map` mapping
JOIN `tmp_user_generated_ids` generated_rows
    ON generated_rows.`legacy_id` = mapping.`legacy_id`
SET mapping.`new_id` = generated_rows.`generated_id`;

DROP TEMPORARY TABLE IF EXISTS `tmp_user_generated_ids`;

INSERT INTO `t_user`
    (`id`, `username`, `phone`, `employee_id`, `password`, `role`, `birthday`, `status`, `create_time`)
SELECT
    mapping.`new_id`,
    legacy.`username`,
    legacy.`phone`,
    CONCAT('LEGACY-', LPAD(legacy.`id`, 4, '0')),
    legacy.`password`,
    CASE WHEN UPPER(legacy.`role`) = 'ADMIN' THEN 'ADMIN' ELSE 'USER' END,
    legacy.`birthday`,
    1,
    NOW()
FROM `user_info` legacy
JOIN `tmp_user_map` mapping ON mapping.`legacy_id` = legacy.`id`
WHERE NOT EXISTS(
    SELECT 1 FROM `t_user` existing_user WHERE existing_user.`id` = mapping.`new_id`
);

UPDATE `t_user` existing_user
JOIN `tmp_user_map` mapping ON mapping.`new_id` = existing_user.`id`
JOIN `user_info` legacy ON legacy.`id` = mapping.`legacy_id`
SET
    existing_user.`phone` = COALESCE(NULLIF(legacy.`phone`, ''), existing_user.`phone`),
    existing_user.`birthday` = COALESCE(legacy.`birthday`, existing_user.`birthday`),
    existing_user.`role` = CASE WHEN UPPER(legacy.`role`) = 'ADMIN' THEN 'ADMIN' ELSE 'USER' END;

-- 重建迁移人员的关系，保留不属于 user_info 的现有 t_user 账号。
DELETE user_org
FROM `t_user_org` user_org
JOIN `tmp_user_map` mapping ON mapping.`new_id` = user_org.`user_id`;

DELETE user_post
FROM `t_user_post` user_post
JOIN `tmp_user_map` mapping ON mapping.`new_id` = user_post.`user_id`;

INSERT INTO `t_user_org` (`user_id`, `org_id`, `org_role`, `is_primary`)
SELECT mapping.`new_id`, 1, '成员', 0
FROM `tmp_user_map` mapping
ON DUPLICATE KEY UPDATE `org_role` = VALUES(`org_role`);

-- 管理组：主任、管理员等管理岗位保留在 org_role。
INSERT INTO `t_user_org` (`user_id`, `org_id`, `org_role`, `is_primary`)
SELECT
    mapping.`new_id`,
    2,
    CASE
        WHEN legacy.`position` LIKE '%主任%' THEN legacy.`position`
        WHEN legacy.`position` LIKE '%管理员%' THEN legacy.`position`
        WHEN legacy.`position` IN ('统计员', '核算员', '安全员', '信息员') THEN legacy.`position`
        ELSE '成员'
    END,
    CASE
        WHEN legacy.`position` NOT LIKE '甲班%'
         AND legacy.`position` NOT LIKE '乙班%' THEN 1
        ELSE 0
    END
FROM `user_info` legacy
JOIN `tmp_user_map` mapping ON mapping.`legacy_id` = legacy.`id`
WHERE legacy.`classes` = '管理组'
ON DUPLICATE KEY UPDATE
    `org_role` = VALUES(`org_role`),
    `is_primary` = VALUES(`is_primary`);

-- 管理组中的甲班/乙班班长同时写入对应生产班组。
INSERT INTO `t_user_org` (`user_id`, `org_id`, `org_role`, `is_primary`)
SELECT
    mapping.`new_id`,
    CASE
        WHEN legacy.`position` LIKE '甲班%' THEN 3
        WHEN legacy.`position` LIKE '乙班%' THEN 4
    END,
    '班长',
    1
FROM `user_info` legacy
JOIN `tmp_user_map` mapping ON mapping.`legacy_id` = legacy.`id`
WHERE legacy.`classes` = '管理组'
  AND (legacy.`position` LIKE '甲班%' OR legacy.`position` LIKE '乙班%')
ON DUPLICATE KEY UPDATE
    `org_role` = VALUES(`org_role`),
    `is_primary` = VALUES(`is_primary`);

-- 甲班、乙班、电工班、维修班、服务组。
INSERT INTO `t_user_org` (`user_id`, `org_id`, `org_role`, `is_primary`)
SELECT
    mapping.`new_id`,
    CASE legacy.`classes`
        WHEN '甲班' THEN 3
        WHEN '乙班' THEN 4
        WHEN '电气组' THEN 5
        WHEN '电工班' THEN 5
        WHEN '维修组' THEN 6
        WHEN '维修班' THEN 6
        WHEN '服务组' THEN 7
    END,
    CASE
        WHEN legacy.`classes` IN ('甲班', '乙班') AND legacy.`position` = '副班长' THEN '副班长'
        WHEN legacy.`classes` IN ('甲班', '乙班') AND legacy.`position` LIKE '%班长%' THEN '班长'
        WHEN legacy.`classes` IN ('维修组', '维修班', '电气组', '电工班')
             AND legacy.`position` IS NOT NULL
             AND legacy.`position` <> '-' THEN legacy.`position`
        ELSE '成员'
    END,
    1
FROM `user_info` legacy
JOIN `tmp_user_map` mapping ON mapping.`legacy_id` = legacy.`id`
WHERE legacy.`classes` IN ('甲班', '乙班', '电气组', '电工班', '维修组', '维修班', '服务组')
ON DUPLICATE KEY UPDATE
    `org_role` = VALUES(`org_role`),
    `is_primary` = VALUES(`is_primary`);

-- 工段：按班组下的同名工段关联。
INSERT INTO `t_user_org` (`user_id`, `org_id`, `org_role`, `is_primary`)
SELECT
    mapping.`new_id`,
    section_org.`id`,
    '成员',
    0
FROM `user_info` legacy
JOIN `tmp_user_map` mapping ON mapping.`legacy_id` = legacy.`id`
JOIN `t_org` team_org
    ON team_org.`org_type` = 'class'
   AND team_org.`org_name` = CASE
        WHEN legacy.`classes` = '电气组' THEN '电工班'
        WHEN legacy.`classes` = '维修组' THEN '维修班'
        ELSE legacy.`classes`
    END
JOIN `t_org` section_org
    ON section_org.`org_type` = 'section'
   AND section_org.`parent_id` = team_org.`id`
   AND section_org.`org_name` = legacy.`section`
WHERE legacy.`section` IS NOT NULL
  AND legacy.`section` <> ''
ON DUPLICATE KEY UPDATE `org_role` = VALUES(`org_role`);

-- 党支部：兼容“第一支部/第二支部/第一党支部/第二党支部”。
INSERT INTO `t_user_org` (`user_id`, `org_id`, `org_role`, `is_primary`)
SELECT
    mapping.`new_id`,
    CASE
        WHEN legacy.`party` LIKE '第一%' THEN 8
        WHEN legacy.`party` LIKE '第二%' THEN 9
    END,
    CASE WHEN legacy.`position` LIKE '%书记%' THEN '书记' ELSE '成员' END,
    0
FROM `user_info` legacy
JOIN `tmp_user_map` mapping ON mapping.`legacy_id` = legacy.`id`
WHERE legacy.`party` LIKE '第一%'
   OR legacy.`party` LIKE '第二%'
ON DUPLICATE KEY UPDATE
    `org_role` = VALUES(`org_role`),
    `is_primary` = VALUES(`is_primary`);

-- 有明确工段和岗位的人员迁移到 t_post/t_user_post。
INSERT INTO `t_post` (`post_name`, `section_id`)
SELECT DISTINCT legacy.`position`, section_org.`id`
FROM `user_info` legacy
JOIN `t_org` team_org
    ON team_org.`org_type` = 'class'
   AND team_org.`org_name` = CASE
        WHEN legacy.`classes` = '电气组' THEN '电工班'
        WHEN legacy.`classes` = '维修组' THEN '维修班'
        ELSE legacy.`classes`
    END
JOIN `t_org` section_org
    ON section_org.`org_type` = 'section'
   AND section_org.`parent_id` = team_org.`id`
   AND section_org.`org_name` = legacy.`section`
WHERE legacy.`section` IS NOT NULL
  AND legacy.`section` <> ''
  AND legacy.`position` IS NOT NULL
  AND legacy.`position` <> '-'
  AND NOT EXISTS(
      SELECT 1
      FROM `t_post` existing_post
      WHERE existing_post.`post_name` = legacy.`position`
        AND existing_post.`section_id` = section_org.`id`
  );

INSERT INTO `t_user_post` (`user_id`, `post_id`, `support_id`, `section_id`, `line`)
SELECT
    mapping.`new_id`,
    post.`id`,
    NULL,
    section_org.`id`,
    CASE
        WHEN legacy.`line` IS NULL OR legacy.`line` = '-' THEN NULL
        ELSE legacy.`line`
    END
FROM `user_info` legacy
JOIN `tmp_user_map` mapping ON mapping.`legacy_id` = legacy.`id`
JOIN `t_org` team_org
    ON team_org.`org_type` = 'class'
   AND team_org.`org_name` = CASE
        WHEN legacy.`classes` = '电气组' THEN '电工班'
        WHEN legacy.`classes` = '维修组' THEN '维修班'
        ELSE legacy.`classes`
    END
JOIN `t_org` section_org
    ON section_org.`org_type` = 'section'
   AND section_org.`parent_id` = team_org.`id`
   AND section_org.`org_name` = legacy.`section`
JOIN `t_post` post
    ON post.`post_name` = legacy.`position`
   AND post.`section_id` = section_org.`id`
WHERE legacy.`section` IS NOT NULL
  AND legacy.`section` <> ''
  AND legacy.`position` IS NOT NULL
  AND legacy.`position` <> '-';

-- 从此不再保留旧人员分类表。
DROP TABLE `user_info`;

DROP TEMPORARY TABLE IF EXISTS `tmp_user_map`;
