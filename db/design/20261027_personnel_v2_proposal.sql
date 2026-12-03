-- ============================================================
-- 人员与组织关系 V2 设计稿
-- 仅创建独立设计库 yancao_personnel_v2，不修改正式库 yancao
-- MySQL 8.0+
-- ============================================================

CREATE DATABASE IF NOT EXISTS `yancao_personnel_v2`
    DEFAULT CHARACTER SET utf8mb4
    COLLATE utf8mb4_0900_ai_ci;

USE `yancao_personnel_v2`;

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

DROP VIEW IF EXISTS `v_user_profile`;
DROP TABLE IF EXISTS `t_user_post`;
DROP TABLE IF EXISTS `t_user_org`;
DROP TABLE IF EXISTS `t_org_role`;
DROP TABLE IF EXISTS `t_post`;
DROP TABLE IF EXISTS `t_org`;
DROP TABLE IF EXISTS `t_user`;

SET FOREIGN_KEY_CHECKS = 1;

-- ------------------------------------------------------------
-- 人员主表
-- ------------------------------------------------------------
CREATE TABLE `t_user` (
    `id` bigint NOT NULL AUTO_INCREMENT,
    `username` varchar(50) NOT NULL COMMENT '姓名，不用于登录',
    `employee_id` varchar(30) NOT NULL COMMENT '工号，用于登录',
    `phone` varchar(20) DEFAULT NULL,
    `password_hash` varchar(100) NOT NULL,
    `role` varchar(20) NOT NULL DEFAULT 'USER' COMMENT '系统权限：ADMIN/USER',
    `status` tinyint NOT NULL DEFAULT 2 COMMENT '0停用 1在职 2待审核',
    `political_status` varchar(30) DEFAULT NULL COMMENT 'MASS/PARTY_MEMBER/PROBATIONARY',
    `birthday` date DEFAULT NULL,
    `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_user_employee_id` (`employee_id`),
    UNIQUE KEY `uk_user_phone` (`phone`),
    KEY `idx_user_status` (`status`),
    CONSTRAINT `chk_user_role` CHECK (`role` IN ('ADMIN', 'USER')),
    CONSTRAINT `chk_user_status` CHECK (`status` IN (0, 1, 2)),
    CONSTRAINT `chk_user_political_status` CHECK (
        `political_status` IS NULL
        OR `political_status` IN ('MASS', 'PARTY_MEMBER', 'PROBATIONARY')
    )
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
  COMMENT = '人员主表';

-- ------------------------------------------------------------
-- 组织树
--   workshop       车间
--   management     管理组
--   team           生产/维修班组
--   section        工段
--   party_branch   党支部
--   party_group    党小组
-- ------------------------------------------------------------
CREATE TABLE `t_org` (
    `id` bigint NOT NULL AUTO_INCREMENT,
    `org_code` varchar(50) NOT NULL COMMENT '稳定组织编码',
    `org_name` varchar(50) NOT NULL,
    `org_type` varchar(30) NOT NULL,
    `parent_id` bigint DEFAULT NULL,
    `sort` int NOT NULL DEFAULT 0,
    `status` tinyint NOT NULL DEFAULT 1 COMMENT '0停用 1正常',
    `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_org_code` (`org_code`),
    UNIQUE KEY `uk_org_parent_type_name` (`parent_id`, `org_type`, `org_name`),
    KEY `idx_org_type_status` (`org_type`, `status`),
    CONSTRAINT `fk_org_parent` FOREIGN KEY (`parent_id`)
        REFERENCES `t_org` (`id`) ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT `chk_org_type` CHECK (
        `org_type` IN (
            'workshop',
            'management',
            'team',
            'section',
            'party_branch',
            'party_group'
        )
    ),
    CONSTRAINT `chk_org_status` CHECK (`status` IN (0, 1))
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
  COMMENT = '组织树';

-- ------------------------------------------------------------
-- 组织角色字典
-- ------------------------------------------------------------
CREATE TABLE `t_org_role` (
    `id` bigint NOT NULL AUTO_INCREMENT,
    `org_type` varchar(30) NOT NULL,
    `role_code` varchar(50) NOT NULL,
    `role_name` varchar(30) NOT NULL,
    `sort` int NOT NULL DEFAULT 0,
    `status` tinyint NOT NULL DEFAULT 1,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_org_role` (`org_type`, `role_code`),
    CONSTRAINT `chk_org_role_type` CHECK (
        `org_type` IN (
            'workshop',
            'management',
            'team',
            'section',
            'party_branch',
            'party_group'
        )
    ),
    CONSTRAINT `chk_org_role_status` CHECK (`status` IN (0, 1))
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
  COMMENT = '组织角色字典';

-- ------------------------------------------------------------
-- 人员组织关系
-- 一个用户可以同时拥有：
--   1条当前班组 + 1条当前管理组 + 1条当前党支部
--   + 1条当前党小组 + 1条当前车间关系
-- ------------------------------------------------------------
CREATE TABLE `t_user_org` (
    `id` bigint NOT NULL AUTO_INCREMENT,
    `user_id` bigint NOT NULL,
    `org_id` bigint NOT NULL,
    `relation_type` varchar(30) NOT NULL COMMENT '通常与 t_org.org_type 相同',
    `role_id` bigint NOT NULL COMMENT '关联 t_org_role',
    `is_current` tinyint NOT NULL DEFAULT 1 COMMENT '1当前关系 0历史关系',
    `start_date` date NOT NULL DEFAULT (CURRENT_DATE),
    `end_date` date DEFAULT NULL,
    `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `current_relation_type` varchar(30)
        GENERATED ALWAYS AS (
            CASE WHEN `is_current` = 1 THEN `relation_type` ELSE NULL END
        ) STORED,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_user_current_relation` (`user_id`, `current_relation_type`),
    KEY `idx_user_org_org` (`org_id`, `is_current`),
    KEY `idx_user_org_role` (`role_id`),
    CONSTRAINT `fk_user_org_user` FOREIGN KEY (`user_id`)
        REFERENCES `t_user` (`id`) ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT `fk_user_org_org` FOREIGN KEY (`org_id`)
        REFERENCES `t_org` (`id`) ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT `fk_user_org_role` FOREIGN KEY (`role_id`)
        REFERENCES `t_org_role` (`id`) ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT `chk_user_org_current` CHECK (`is_current` IN (0, 1)),
    CONSTRAINT `chk_user_org_relation_type` CHECK (
        `relation_type` IN (
            'workshop',
            'management',
            'team',
            'section',
            'party_branch',
            'party_group'
        )
    ),
    CONSTRAINT `chk_user_org_dates` CHECK (
        `end_date` IS NULL OR `end_date` >= `start_date`
    )
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
  COMMENT = '人员组织关系和历史';

-- ------------------------------------------------------------
-- 岗位字典
-- 岗位归属工段，工段归属班组
-- ------------------------------------------------------------
CREATE TABLE `t_post` (
    `id` bigint NOT NULL AUTO_INCREMENT,
    `post_code` varchar(50) NOT NULL,
    `post_name` varchar(50) NOT NULL,
    `section_id` bigint NOT NULL,
    `status` tinyint NOT NULL DEFAULT 1,
    `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_post_code` (`post_code`),
    UNIQUE KEY `uk_post_section_name` (`section_id`, `post_name`),
    CONSTRAINT `fk_post_section` FOREIGN KEY (`section_id`)
        REFERENCES `t_org` (`id`) ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT `chk_post_status` CHECK (`status` IN (0, 1))
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
  COMMENT = '岗位字典';

-- ------------------------------------------------------------
-- 人员岗位关系
-- 主岗位和辅岗位都使用独立记录，支持多岗位和历史
-- ------------------------------------------------------------
CREATE TABLE `t_user_post` (
    `id` bigint NOT NULL AUTO_INCREMENT,
    `user_id` bigint NOT NULL,
    `post_id` bigint NOT NULL,
    `assignment_type` varchar(20) NOT NULL COMMENT 'PRIMARY/SUPPORT',
    `line_code` varchar(30) DEFAULT NULL COMMENT 'A/B/LEAF_A/SILK_A 等',
    `is_current` tinyint NOT NULL DEFAULT 1,
    `start_date` date NOT NULL DEFAULT (CURRENT_DATE),
    `end_date` date DEFAULT NULL,
    `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `current_assignment_key` varchar(80)
        GENERATED ALWAYS AS (
            CASE
                WHEN `is_current` = 1
                    THEN CONCAT(`post_id`, ':', COALESCE(`line_code`, ''))
                ELSE NULL
            END
        ) STORED,
    `current_primary_marker` tinyint
        GENERATED ALWAYS AS (
            CASE
                WHEN `is_current` = 1 AND `assignment_type` = 'PRIMARY' THEN 1
                ELSE NULL
            END
        ) STORED,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_user_current_assignment` (`user_id`, `current_assignment_key`),
    UNIQUE KEY `uk_user_current_primary` (`user_id`, `current_primary_marker`),
    KEY `idx_user_post_post` (`post_id`, `is_current`),
    CONSTRAINT `fk_user_post_user` FOREIGN KEY (`user_id`)
        REFERENCES `t_user` (`id`) ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT `fk_user_post_post` FOREIGN KEY (`post_id`)
        REFERENCES `t_post` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT `chk_user_post_type` CHECK (`assignment_type` IN ('PRIMARY', 'SUPPORT')),
    CONSTRAINT `chk_user_post_current` CHECK (`is_current` IN (0, 1)),
    CONSTRAINT `chk_user_post_dates` CHECK (
        `end_date` IS NULL OR `end_date` >= `start_date`
    )
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
  COMMENT = '人员岗位关系和历史';

-- ------------------------------------------------------------
-- 基础组织数据
-- ------------------------------------------------------------
INSERT INTO `t_org`
    (`id`, `org_code`, `org_name`, `org_type`, `parent_id`, `sort`, `status`)
VALUES
    (1,  'WORKSHOP_ZSCJ',       '制丝车间',     'workshop',      NULL, 10, 1),
    (2,  'MGMT_ZSCJ',           '管理组',       'management',    1,    20, 1),
    (3,  'TEAM_JIA',            '甲班',         'team',          1,    30, 1),
    (4,  'TEAM_YI',             '乙班',         'team',          1,    40, 1),
    (5,  'TEAM_ELECTRIC',       '电工班',       'team',          1,    50, 1),
    (6,  'TEAM_MAINTENANCE',    '维修班',       'team',          1,    60, 1),
    (7,  'TEAM_SERVICE',        '服务组',       'team',          1,    70, 1),
    (8,  'PARTY_FIRST',         '第一党支部',   'party_branch',  1,    80, 1),
    (9,  'PARTY_SECOND',        '第二党支部',   'party_branch',  1,    90, 1),

    (10, 'SEC_JIA_VACUUM',      '真空回潮段',   'section',       3,    10, 1),
    (11, 'SEC_JIA_LEAF',        '储叶加料段',   'section',       3,    20, 1),
    (12, 'SEC_JIA_CUT',         '切丝段',       'section',       3,    30, 1),
    (13, 'SEC_JIA_BLEND',       '掺配加香段',   'section',       3,    40, 1),
    (14, 'SEC_JIA_CONTROL',     '中控室',       'section',       3,    50, 1),
    (15, 'SEC_JIA_STEM',        '梗线段',       'section',       3,    60, 1),

    (16, 'SEC_YI_VACUUM',       '真空回潮段',   'section',       4,    10, 1),
    (17, 'SEC_YI_LEAF',         '储叶加料段',   'section',       4,    20, 1),
    (18, 'SEC_YI_CUT',          '切丝段',       'section',       4,    30, 1),
    (19, 'SEC_YI_BLEND',        '掺配加香段',   'section',       4,    40, 1),
    (20, 'SEC_YI_CONTROL',      '中控室',       'section',       4,    50, 1),
    (21, 'SEC_YI_STEM',         '梗线段',       'section',       4,    60, 1),

    (22, 'PG_FIRST_JIA',        '甲小组',       'party_group',   8,    10, 1),
    (23, 'PG_FIRST_WHITE',      '白小组',       'party_group',   8,    20, 1),
    (24, 'PG_SECOND_YI',        '乙小组',       'party_group',   9,    10, 1),
    (25, 'PG_SECOND_WHITE',     '白小组',       'party_group',   9,    20, 1);

-- ------------------------------------------------------------
-- 基础角色数据
-- ------------------------------------------------------------
INSERT INTO `t_org_role`
    (`id`, `org_type`, `role_code`, `role_name`, `sort`, `status`)
VALUES
    (1,  'workshop',     'MEMBER',                 '成员',       10, 1),

    (2,  'management',   'MEMBER',                 '成员',       10, 1),
    (3,  'management',   'DIRECTOR',               '主任',       20, 1),
    (4,  'management',   'DEPUTY_DIRECTOR',        '副主任',     30, 1),
    (5,  'management',   'ADMINISTRATOR',          '管理员',     40, 1),
    (6,  'management',   'STATISTICIAN',           '统计员',     50, 1),
    (7,  'management',   'ACCOUNTANT',             '核算员',     60, 1),
    (8,  'management',   'SAFETY_OFFICER',         '安全员',     70, 1),
    (9,  'management',   'INFORMATION_OFFICER',    '信息员',     80, 1),

    (10, 'team',         'MEMBER',                 '成员',       10, 1),
    (11, 'team',         'TEAM_LEADER',            '班长',       20, 1),
    (12, 'team',         'DEPUTY_TEAM_LEADER',     '副班长',     30, 1),
    (13, 'team',         'GROUP_LEADER',           '组长',       40, 1),

    (14, 'section',      'MEMBER',                 '成员',       10, 1),

    (15, 'party_branch', 'MEMBER',                 '成员',       10, 1),
    (16, 'party_branch', 'SECRETARY',              '书记',       20, 1),
    (17, 'party_branch', 'COMMITTEE_MEMBER',       '委员',       30, 1),

    (18, 'party_group',  'MEMBER',                 '成员',       10, 1),
    (19, 'party_group',  'GROUP_LEADER',           '组长',       20, 1),

    (20, 'management',   'PROCESS_ADMIN',          '工艺管理员', 90, 1),
    (21, 'management',   'MECHANICAL_ADMIN',       '机械管理员', 100, 1),
    (22, 'management',   'ELECTRICAL_ADMIN',       '电器管理员', 110, 1),
    (23, 'team',         'LEAF_GROUP',             '叶组',       50, 1),
    (24, 'team',         'SILK_GROUP',             '丝组',       60, 1);

-- ------------------------------------------------------------
-- 基础岗位数据
-- ------------------------------------------------------------
INSERT INTO `t_post`
    (`post_code`, `post_name`, `section_id`, `status`)
VALUES
    ('JIA_VACUUM_OUT',     '片烟出库',   10, 1),
    ('JIA_VACUUM_IN',      '片烟入库',   10, 1),
    ('JIA_VACUUM_ROBOT',   '机械手',     10, 1),
    ('JIA_LEAF_BOX_A',     '翻箱机A',    11, 1),
    ('JIA_CUT_MACHINE_A',  '切丝机A',    12, 1),
    ('JIA_BLEND_FLAVOR_A', '加香机A',    13, 1),
    ('YI_CUT_MACHINE_A',   '切丝机A',    18, 1),
    ('YI_BLEND_FLAVOR_A',  '加香机A',    19, 1);

-- ------------------------------------------------------------
-- 登录/人员详情视图
-- 只返回当前有效关系
-- ------------------------------------------------------------
CREATE VIEW `v_user_profile` AS
SELECT
    u.`id`                      AS `user_id`,
    u.`username`,
    u.`employee_id`,
    u.`phone`,
    u.`role`,
    u.`status`,
    u.`political_status`,

    workshop.`id`               AS `workshop_id`,
    workshop.`org_name`         AS `workshop_name`,

    team.`id`                   AS `team_id`,
    team.`org_name`             AS `team_name`,
    team_role.`role_code`       AS `team_role_code`,
    team_role.`role_name`       AS `team_role_name`,

    management.`id`             AS `management_id`,
    management.`org_name`       AS `management_name`,
    management_role.`role_code` AS `management_role_code`,
    management_role.`role_name` AS `management_role_name`,

    party_branch.`id`               AS `party_branch_id`,
    party_branch.`org_name`         AS `party_branch_name`,
    party_branch_role.`role_code`   AS `party_branch_role_code`,
    party_branch_role.`role_name`   AS `party_branch_role_name`,

    party_group.`id`               AS `party_group_id`,
    party_group.`org_name`         AS `party_group_name`,
    party_group_role.`role_code`   AS `party_group_role_code`,
    party_group_role.`role_name`   AS `party_group_role_name`
FROM `t_user` u
LEFT JOIN `t_user_org` workshop_rel
    ON workshop_rel.`user_id` = u.`id`
   AND workshop_rel.`relation_type` = 'workshop'
   AND workshop_rel.`is_current` = 1
LEFT JOIN `t_org` workshop ON workshop.`id` = workshop_rel.`org_id`

LEFT JOIN `t_user_org` team_rel
    ON team_rel.`user_id` = u.`id`
   AND team_rel.`relation_type` = 'team'
   AND team_rel.`is_current` = 1
LEFT JOIN `t_org` team ON team.`id` = team_rel.`org_id`
LEFT JOIN `t_org_role` team_role ON team_role.`id` = team_rel.`role_id`

LEFT JOIN `t_user_org` management_rel
    ON management_rel.`user_id` = u.`id`
   AND management_rel.`relation_type` = 'management'
   AND management_rel.`is_current` = 1
LEFT JOIN `t_org` management ON management.`id` = management_rel.`org_id`
LEFT JOIN `t_org_role` management_role ON management_role.`id` = management_rel.`role_id`

LEFT JOIN `t_user_org` party_branch_rel
    ON party_branch_rel.`user_id` = u.`id`
   AND party_branch_rel.`relation_type` = 'party_branch'
   AND party_branch_rel.`is_current` = 1
LEFT JOIN `t_org` party_branch ON party_branch.`id` = party_branch_rel.`org_id`
LEFT JOIN `t_org_role` party_branch_role ON party_branch_role.`id` = party_branch_rel.`role_id`

LEFT JOIN `t_user_org` party_group_rel
    ON party_group_rel.`user_id` = u.`id`
   AND party_group_rel.`relation_type` = 'party_group'
   AND party_group_rel.`is_current` = 1
LEFT JOIN `t_org` party_group ON party_group.`id` = party_group_rel.`org_id`
LEFT JOIN `t_org_role` party_group_role ON party_group_role.`id` = party_group_rel.`role_id`;

-- ------------------------------------------------------------
-- 关系示例（注释，不插入数据）
-- ------------------------------------------------------------
-- 甲班班长：
--   team(甲班, TEAM_LEADER)
--   management(管理组, MEMBER)
--   party_branch(第一党支部, MEMBER)
--   party_group(甲小组, MEMBER)
--
-- 甲班普通员工：
--   team(甲班, MEMBER)
--
-- 甲班党员员工：
--   team(甲班, MEMBER)
--   party_branch(第一党支部, MEMBER)
--   party_group(甲小组, MEMBER)
--
-- 管理组主任：
--   management(管理组, DIRECTOR)
--
-- 电工班组长：
--   team(电工班, GROUP_LEADER)
