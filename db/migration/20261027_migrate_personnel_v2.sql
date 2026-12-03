-- ============================================================
-- 人员数据库 V2 重建脚本
-- 执行目标：yancao
-- 说明：旧人员数据为测试假数据，备份后不再迁入；
--       重建后只生成 1001、1002、1003 三个测试账号。
-- ============================================================

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- ------------------------------------------------------------
-- 1. 备份现有人员相关表
-- ------------------------------------------------------------
DROP TABLE IF EXISTS `bak_personnel_v1_t_user_20261027`;
CREATE TABLE `bak_personnel_v1_t_user_20261027` LIKE `t_user`;
INSERT INTO `bak_personnel_v1_t_user_20261027` SELECT * FROM `t_user`;

DROP TABLE IF EXISTS `bak_personnel_v1_t_org_20261027`;
CREATE TABLE `bak_personnel_v1_t_org_20261027` LIKE `t_org`;
INSERT INTO `bak_personnel_v1_t_org_20261027` SELECT * FROM `t_org`;

DROP TABLE IF EXISTS `bak_personnel_v1_t_user_org_20261027`;
CREATE TABLE `bak_personnel_v1_t_user_org_20261027` LIKE `t_user_org`;
INSERT INTO `bak_personnel_v1_t_user_org_20261027` SELECT * FROM `t_user_org`;

DROP TABLE IF EXISTS `bak_personnel_v1_t_post_20261027`;
CREATE TABLE `bak_personnel_v1_t_post_20261027` LIKE `t_post`;
INSERT INTO `bak_personnel_v1_t_post_20261027` SELECT * FROM `t_post`;

DROP TABLE IF EXISTS `bak_personnel_v1_t_user_post_20261027`;
CREATE TABLE `bak_personnel_v1_t_user_post_20261027` LIKE `t_user_post`;
INSERT INTO `bak_personnel_v1_t_user_post_20261027` SELECT * FROM `t_user_post`;

DROP VIEW IF EXISTS `v_user_profile`;
DROP TABLE IF EXISTS `t_user_post`;
DROP TABLE IF EXISTS `t_user_org`;
DROP TABLE IF EXISTS `t_org_role`;
DROP TABLE IF EXISTS `t_post`;
DROP TABLE IF EXISTS `t_org`;
DROP TABLE IF EXISTS `t_user`;

-- ------------------------------------------------------------
-- 2. 人员主表
-- ------------------------------------------------------------
CREATE TABLE `t_user` (
    `id` bigint NOT NULL AUTO_INCREMENT,
    `username` varchar(50) NOT NULL COMMENT '姓名',
    `employee_id` varchar(30) NOT NULL COMMENT '工号，用于登录',
    `phone` varchar(20) DEFAULT NULL COMMENT '手机号，用于登录',
    `password_hash` varchar(100) NOT NULL,
    `role` varchar(20) NOT NULL DEFAULT 'USER' COMMENT '系统角色：ADMIN/USER',
    `status` tinyint NOT NULL DEFAULT 2 COMMENT '0停用 1在职 2待审核',
    `political_status` varchar(30) DEFAULT NULL,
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
-- 3. 组织树
-- ------------------------------------------------------------
CREATE TABLE `t_org` (
    `id` bigint NOT NULL AUTO_INCREMENT,
    `org_code` varchar(50) NOT NULL,
    `org_name` varchar(50) NOT NULL,
    `org_type` varchar(30) NOT NULL,
    `parent_id` bigint DEFAULT NULL,
    `sort` int NOT NULL DEFAULT 0,
    `status` tinyint NOT NULL DEFAULT 1,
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

-- 保留原组织 ID，避免其他业务表的工段引用失效。
INSERT INTO `t_org`
    (`id`, `org_code`, `org_name`, `org_type`, `parent_id`, `sort`, `status`)
VALUES
    (1,  'WORKSHOP_ZSCJ',    '制丝车间',     'workshop',     NULL, 10, 1),
    (2,  'MGMT_ZSCJ',        '管理组',       'management',   1,    20, 1),
    (3,  'TEAM_JIA',         '甲班',         'team',          1,    30, 1),
    (4,  'TEAM_YI',          '乙班',         'team',          1,    40, 1),
    (5,  'TEAM_ELECTRIC',    '电工班',       'team',          1,    50, 1),
    (6,  'TEAM_MAINTENANCE', '维修班',       'team',          1,    60, 1),
    (7,  'TEAM_SERVICE',     '服务组',       'team',          1,    70, 1),
    (8,  'PARTY_FIRST',      '第一党支部',   'party_branch',  1,    80, 1),
    (9,  'PARTY_SECOND',     '第二党支部',   'party_branch',  1,    90, 1),

    (10, 'SEC_JIA_VACUUM',   '真空回潮段',   'section',       3,    10, 1),
    (11, 'SEC_JIA_LEAF',     '储叶加料段',   'section',       3,    20, 1),
    (12, 'SEC_JIA_CUT',      '切丝段',       'section',       3,    30, 1),
    (13, 'SEC_JIA_BLEND',    '掺配加香段',   'section',       3,    40, 1),
    (14, 'SEC_JIA_CONTROL',  '中控室',       'section',       3,    50, 1),
    (15, 'SEC_YI_VACUUM',    '真空回潮段',   'section',       4,    10, 1),
    (16, 'SEC_YI_LEAF',      '储叶加料段',   'section',       4,    20, 1),
    (17, 'SEC_YI_CUT',       '切丝段',       'section',       4,    30, 1),
    (18, 'SEC_YI_BLEND',     '掺配加香段',   'section',       4,    40, 1),
    (19, 'SEC_YI_CONTROL',   '中控室',       'section',       4,    50, 1),

    (20, 'SEC_JIA_STEM',     '梗线段',       'section',       3,    60, 1),
    (21, 'SEC_YI_STEM',      '梗线段',       'section',       4,    60, 1),
    (22, 'PG_FIRST_JIA',     '甲小组',       'party_group',   8,    10, 1),
    (23, 'PG_FIRST_WHITE',   '白小组',       'party_group',   8,    20, 1),
    (24, 'PG_SECOND_YI',     '乙小组',       'party_group',   9,    10, 1),
    (25, 'PG_SECOND_WHITE',  '白小组',       'party_group',   9,    20, 1);

-- ------------------------------------------------------------
-- 4. 组织角色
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

INSERT INTO `t_org_role`
    (`id`, `org_type`, `role_code`, `role_name`, `sort`, `status`)
VALUES
    (1,  'workshop',     'MEMBER',              '成员',       10, 1),

    (2,  'management',   'MEMBER',              '成员',       10, 1),
    (3,  'management',   'DIRECTOR',            '主任',       20, 1),
    (4,  'management',   'DEPUTY_DIRECTOR',     '副主任',     30, 1),
    (5,  'management',   'ADMINISTRATOR',       '管理员',     40, 1),
    (6,  'management',   'STATISTICIAN',        '统计员',     50, 1),
    (7,  'management',   'ACCOUNTANT',          '核算员',     60, 1),
    (8,  'management',   'SAFETY_OFFICER',      '安全员',     70, 1),
    (9,  'management',   'INFORMATION_OFFICER', '信息员',     80, 1),
    (20, 'management',   'PROCESS_ADMIN',       '工艺管理员', 90, 1),
    (21, 'management',   'MECHANICAL_ADMIN',    '机械管理员', 100, 1),
    (22, 'management',   'ELECTRICAL_ADMIN',    '电器管理员', 110, 1),

    (10, 'team',         'MEMBER',              '成员',       10, 1),
    (11, 'team',         'TEAM_LEADER',         '班长',       20, 1),
    (12, 'team',         'DEPUTY_TEAM_LEADER',  '副班长',     30, 1),
    (13, 'team',         'GROUP_LEADER',        '组长',       40, 1),
    (23, 'team',         'LEAF_GROUP',          '叶组',       50, 1),
    (24, 'team',         'SILK_GROUP',          '丝组',       60, 1),

    (14, 'section',      'MEMBER',              '成员',       10, 1),

    (15, 'party_branch', 'MEMBER',              '成员',       10, 1),
    (16, 'party_branch', 'SECRETARY',           '书记',       20, 1),
    (17, 'party_branch', 'COMMITTEE_MEMBER',    '委员',       30, 1),

    (18, 'party_group',  'MEMBER',              '成员',       10, 1),
    (19, 'party_group',  'GROUP_LEADER',        '组长',       20, 1);

-- ------------------------------------------------------------
-- 5. 人员组织关系
-- ------------------------------------------------------------
CREATE TABLE `t_user_org` (
    `id` bigint NOT NULL AUTO_INCREMENT,
    `user_id` bigint NOT NULL,
    `org_id` bigint NOT NULL,
    `relation_type` varchar(30) NOT NULL,
    `role_id` bigint NOT NULL,
    `is_current` tinyint NOT NULL DEFAULT 1,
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
-- 6. 岗位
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

INSERT INTO `t_post`
    (`id`, `post_code`, `post_name`, `section_id`, `status`)
VALUES
    (1, 'JIA_VACUUM_OUT',     '片烟出库', 10, 1),
    (2, 'JIA_VACUUM_IN',      '片烟入库', 10, 1),
    (3, 'JIA_VACUUM_ROBOT',   '机械手',   10, 1),
    (4, 'JIA_LEAF_BOX_A',     '翻箱机A',  11, 1),
    (5, 'JIA_CUT_MACHINE_A',  '切丝机A',  12, 1),
    (6, 'JIA_BLEND_FLAVOR_A', '加香机A',  13, 1),
    (7, 'YI_CUT_MACHINE_A',   '切丝机A',  17, 1),
    (8, 'YI_BLEND_FLAVOR_A',  '加香机A',  18, 1);

-- ------------------------------------------------------------
-- 7. 人员岗位关系
-- ------------------------------------------------------------
CREATE TABLE `t_user_post` (
    `id` bigint NOT NULL AUTO_INCREMENT,
    `user_id` bigint NOT NULL,
    `post_id` bigint NOT NULL,
    `assignment_type` varchar(20) NOT NULL,
    `line_code` varchar(30) DEFAULT NULL,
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

SET FOREIGN_KEY_CHECKS = 1;

-- ------------------------------------------------------------
-- 8. 三个测试账号
-- 密码均为 123456
-- ------------------------------------------------------------
INSERT INTO `t_user`
    (`id`, `username`, `employee_id`, `phone`, `password_hash`, `role`, `status`,
     `political_status`, `birthday`)
VALUES
    (1, '测试管理员', '1001', '13800000001', '123456', 'ADMIN', 1, 'PARTY_MEMBER', '1985-01-01'),
    (2, '测试班长',   '1002', '13800000002', '123456', 'USER',  1, 'PARTY_MEMBER', '1990-01-01'),
    (3, '测试员工',   '1003', '13800000003', '123456', 'USER',  1, 'PARTY_MEMBER', '1995-01-01');

-- 管理员：管理组主任 + 第一党支部
-- 班长：甲班班长 + 管理组成员 + 第一党支部 + 甲小组
-- 员工：甲班成员 + 第一党支部 + 甲小组
INSERT INTO `t_user_org`
    (`user_id`, `org_id`, `relation_type`, `role_id`, `is_current`, `start_date`)
VALUES
    (1, 1, 'workshop',     1,  1, CURRENT_DATE),
    (1, 2, 'management',   3,  1, CURRENT_DATE),
    (1, 8, 'party_branch', 15, 1, CURRENT_DATE),
    (1, 22, 'party_group',  18, 1, CURRENT_DATE),

    (2, 1, 'workshop',     1,  1, CURRENT_DATE),
    (2, 3, 'team',         11, 1, CURRENT_DATE),
    (2, 2, 'management',   2,  1, CURRENT_DATE),
    (2, 8, 'party_branch', 15, 1, CURRENT_DATE),
    (2, 22, 'party_group',  18, 1, CURRENT_DATE),

    (3, 1, 'workshop',     1,  1, CURRENT_DATE),
    (3, 3, 'team',         10, 1, CURRENT_DATE),
    (3, 8, 'party_branch', 15, 1, CURRENT_DATE),
    (3, 22, 'party_group',  18, 1, CURRENT_DATE);

INSERT INTO `t_user_post`
    (`user_id`, `post_id`, `assignment_type`, `line_code`, `is_current`, `start_date`)
VALUES
    (2, 1, 'PRIMARY', 'A', 1, CURRENT_DATE),
    (3, 2, 'PRIMARY', 'A', 1, CURRENT_DATE),
    (3, 3, 'SUPPORT', 'A', 1, CURRENT_DATE);

-- ------------------------------------------------------------
-- 9. 人员详情视图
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
    party_branch.`id`             AS `party_branch_id`,
    party_branch.`org_name`       AS `party_branch_name`,
    party_branch_role.`role_code` AS `party_branch_role_code`,
    party_branch_role.`role_name` AS `party_branch_role_name`,
    party_group.`id`              AS `party_group_id`,
    party_group.`org_name`        AS `party_group_name`,
    party_group_role.`role_code`  AS `party_group_role_code`,
    party_group_role.`role_name`  AS `party_group_role_name`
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
-- 10. 检查结果
-- ------------------------------------------------------------
SELECT
    (SELECT COUNT(*) FROM `t_user`) AS users,
    (SELECT COUNT(*) FROM `t_org`) AS orgs,
    (SELECT COUNT(*) FROM `t_org_role`) AS roles,
    (SELECT COUNT(*) FROM `t_user_org`) AS user_orgs,
    (SELECT COUNT(*) FROM `t_post`) AS posts,
    (SELECT COUNT(*) FROM `t_user_post`) AS user_posts;
