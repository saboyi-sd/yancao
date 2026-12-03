-- 工单、岗位任务、三级审批与双确认交班 v3（整理版）
-- 前置条件：目标库已具备基础表 section_type、t_user、t_org、t_org_role、
-- t_user_org、t_user_post、t_post、work、verification_data。
-- 本脚本可重复执行；旧表 work、verification_data 不删除。

SET @post_line_scope_exists = (
    SELECT COUNT(*)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 't_post'
      AND COLUMN_NAME = 'line_scope'
);
SET @post_line_scope_sql = IF(
    @post_line_scope_exists = 0,
    'ALTER TABLE t_post ADD COLUMN line_scope varchar(20) NOT NULL DEFAULT ''SPECIFIC'' AFTER post_name',
    'SELECT 1'
);
PREPARE post_line_scope_stmt FROM @post_line_scope_sql;
EXECUTE post_line_scope_stmt;
DEALLOCATE PREPARE post_line_scope_stmt;

UPDATE t_post
SET line_scope = 'ALL'
WHERE post_name IN ('预混柜', '储叶柜', '混丝柜', '丝库', '膨化烟丝掺兑');

INSERT INTO t_post (post_code, post_name, line_scope, section_id, status)
SELECT CONCAT('POST_', UUID()), seed.post_name, 'ALL', section_org.id, 1
FROM t_org section_org
JOIN (
    SELECT '预混柜' AS post_name, '储叶加料段' AS section_name
    UNION ALL SELECT '储叶柜', '储叶加料段'
    UNION ALL SELECT '混丝柜', '掺配加香段'
    UNION ALL SELECT '丝库', '掺配加香段'
    UNION ALL SELECT '膨化烟丝掺兑', '掺配加香段'
) seed ON seed.section_name = section_org.org_name
WHERE section_org.org_type = 'section'
  AND section_org.status = 1
ON DUPLICATE KEY UPDATE
    line_scope = 'ALL',
    status = 1;

DELETE duplicate_post
FROM t_user_post duplicate_post
JOIN t_user_post keep_post
  ON keep_post.user_id = duplicate_post.user_id
 AND keep_post.post_id = duplicate_post.post_id
 AND keep_post.is_current = 1
 AND duplicate_post.is_current = 1
 AND keep_post.id < duplicate_post.id
JOIN t_post post ON post.id = duplicate_post.post_id
WHERE post.line_scope = 'ALL';

UPDATE t_user_post user_post
JOIN t_post post ON post.id = user_post.post_id
SET user_post.line_code = NULL
WHERE post.line_scope = 'ALL'
  AND user_post.is_current = 1;

CREATE TABLE IF NOT EXISTS `shift_definition` (
    `shift_type` varchar(20) NOT NULL,
    `shift_name` varchar(30) NOT NULL,
    `start_time` time NOT NULL,
    `end_time` time NOT NULL,
    `cross_day` tinyint NOT NULL DEFAULT 0,
    `sort` int NOT NULL DEFAULT 0,
    PRIMARY KEY (`shift_type`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci
  COMMENT='班次时间定义';

INSERT INTO `shift_definition`
    (`shift_type`, `shift_name`, `start_time`, `end_time`, `cross_day`, `sort`)
VALUES
    ('DAY', '白班', '08:00:00', '16:00:00', 0, 10),
    ('MID', '中班', '16:00:00', '08:00:00', 1, 20)
ON DUPLICATE KEY UPDATE
    `shift_name` = VALUES(`shift_name`),
    `start_time` = VALUES(`start_time`),
    `end_time` = VALUES(`end_time`),
    `cross_day` = VALUES(`cross_day`),
    `sort` = VALUES(`sort`);

CREATE TABLE IF NOT EXISTS `verification_segment` (
    `id` bigint NOT NULL AUTO_INCREMENT,
    `segment_code` varchar(50) NOT NULL,
    `segment_name` varchar(50) NOT NULL,
    `section_type_id` int NOT NULL,
    `page_path` varchar(200) NOT NULL,
    `required_count` int NOT NULL DEFAULT 1,
    `sort` int NOT NULL DEFAULT 0,
    `status` tinyint NOT NULL DEFAULT 1,
    `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_verification_segment_code` (`segment_code`),
    UNIQUE KEY `uk_verification_segment_name` (`segment_name`),
    KEY `idx_verification_segment_section` (`section_type_id`, `status`, `sort`),
    CONSTRAINT `fk_verification_segment_section`
        FOREIGN KEY (`section_type_id`) REFERENCES `section_type` (`id`)
        ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci
  COMMENT='岗位验证段定义';

INSERT INTO `verification_segment`
    (`segment_code`, `segment_name`, `section_type_id`, `page_path`, `required_count`, `sort`, `status`)
VALUES
    ('STRIP_OUT', '片烟出库', 1, '/pages/position/strip-tobacco-warehousing', 2, 10, 1),
    ('ROBOT_ARM', '机械手', 1, '/pages/position/robot-arm', 3, 20, 1),
    ('SLICER', '切片机', 1, '/pages/position/slicing-machine', 4, 30, 1),
    ('VACUUM', '真空回潮', 1, '/pages/position/vacuum-reconditioning', 2, 40, 1),
    ('BOX_TURNER', '翻箱机', 2, '/pages/position/box-turning-machine', 2, 50, 1),
    ('LOOSE_MOISTURE', '松散回潮', 2, '/pages/position/loose-moisture', 3, 60, 1),
    ('LASER_CLEANING', '激光除杂', 2, '/pages/position/laser-cleaning', 2, 70, 1),
    ('PRE_MIX', '预混柜', 2, '/pages/position/pre-mix-cabinet', 6, 80, 1),
    ('FEEDING_MACHINE', '加料机', 2, '/pages/position/feeding-machine', 3, 90, 1),
    ('LEAF_STORAGE', '储叶柜', 2, '/pages/position/leaf-storage-cabinet', 2, 100, 1),
    ('TEMP_HUMIDITY', '增温增湿', 3, '/pages/position/temperature-humidity', 3, 110, 1),
    ('CUTTING_MACHINE', '切丝机', 3, '/pages/position/cutting-machine', 2, 120, 1),
    ('DRYING_MACHINE', '烘丝机', 3, '/pages/position/drying-machine', 5, 130, 1),
    ('EXPANDED_TOBACCO', '膨化烟丝掺兑', 4, '/pages/position/expanded-tobacco', 3, 140, 1),
    ('FLAVORING_MACHINE', '加香机', 4, '/pages/position/flavoring-machine', 7, 150, 1),
    ('RESIDUAL_TOBACCO', '残烟丝', 4, '/pages/position/residual-tobacco', 3, 160, 1),
    ('SILK_MIXING', '混丝柜', 4, '/pages/position/silk-mixing-cabinet', 3, 170, 1),
    ('PACKING_STATION', '装箱站', 4, '/pages/position/packing-station', 3, 180, 1),
    ('SILK_STORAGE', '丝库', 4, '/pages/position/silk-storage', 2, 190, 1)
ON DUPLICATE KEY UPDATE
    `section_type_id` = VALUES(`section_type_id`),
    `page_path` = VALUES(`page_path`),
    `required_count` = VALUES(`required_count`),
    `sort` = VALUES(`sort`),
    `status` = VALUES(`status`);

-- 兼容旧版脚本误加的字段。岗位进度只保存在 work_order_task.data_count。
SET @segment_data_count_exists = (
    SELECT COUNT(*)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'verification_segment'
      AND COLUMN_NAME = 'data_count'
);
SET @segment_data_count_sql = IF(
    @segment_data_count_exists > 0,
    'ALTER TABLE verification_segment DROP COLUMN data_count',
    'SELECT 1'
);
PREPARE segment_data_count_stmt FROM @segment_data_count_sql;
EXECUTE segment_data_count_stmt;
DEALLOCATE PREPARE segment_data_count_stmt;

CREATE TABLE IF NOT EXISTS `user_scope_role` (
    `id` bigint NOT NULL AUTO_INCREMENT,
    `user_id` bigint NOT NULL,
    `role_code` varchar(50) NOT NULL,
    `scope_type` varchar(30) NOT NULL,
    `scope_id` bigint NOT NULL DEFAULT 0,
    `is_active` tinyint NOT NULL DEFAULT 1,
    `start_date` date DEFAULT NULL,
    `end_date` date DEFAULT NULL,
    `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_user_scope_role` (`user_id`, `role_code`, `scope_type`, `scope_id`),
    KEY `idx_user_scope_role_user` (`user_id`, `is_active`),
    KEY `idx_user_scope_role_scope` (`role_code`, `scope_type`, `scope_id`, `is_active`),
    CONSTRAINT `fk_user_scope_role_user` FOREIGN KEY (`user_id`)
        REFERENCES `t_user` (`id`) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci
  COMMENT='用户审批角色与数据范围';

CREATE TABLE IF NOT EXISTS `verification_step_config` (
    `step_code` varchar(30) NOT NULL,
    `step_name` varchar(30) NOT NULL,
    `step_order` int NOT NULL,
    `required_role_code` varchar(50) NOT NULL,
    `scope_type` varchar(30) NOT NULL,
    `status` tinyint NOT NULL DEFAULT 1,
    PRIMARY KEY (`step_code`),
    UNIQUE KEY `uk_verification_step_order` (`step_order`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci
  COMMENT='验证步骤与角色配置';

INSERT INTO `verification_step_config`
    (`step_code`, `step_name`, `step_order`, `required_role_code`, `scope_type`, `status`)
VALUES
    ('SECTION_LEADER', '段长验证', 1, 'SECTION_LEADER', 'SECTION', 1),
    ('FOLLOWER_VERIFIER', '跟班验证', 2, 'FOLLOWER_VERIFIER', 'TEAM', 1),
    ('WORKSHOP_VERIFIER', '车间验证', 3, 'WORKSHOP_VERIFIER', 'WORKSHOP', 1)
ON DUPLICATE KEY UPDATE
    `step_name` = VALUES(`step_name`),
    `step_order` = VALUES(`step_order`),
    `required_role_code` = VALUES(`required_role_code`),
    `scope_type` = VALUES(`scope_type`),
    `status` = VALUES(`status`);

CREATE TABLE IF NOT EXISTS `work_order` (
    `id` bigint NOT NULL AUTO_INCREMENT,
    `batch_no` varchar(100) NOT NULL,
    `brand` varchar(255) NOT NULL,
    `line_code` varchar(30) NOT NULL,
    `production_date` date NOT NULL,
    `shift_type` varchar(20) NOT NULL,
    `team_code` varchar(10) NOT NULL,
    `class_id` bigint DEFAULT NULL,
    `created_by` bigint NOT NULL,
    `status` varchar(30) NOT NULL DEFAULT 'IN_VERIFICATION',
    `yield` varchar(50) DEFAULT NULL,
    `number` varchar(50) DEFAULT NULL,
    `remark` varchar(500) DEFAULT NULL,
    `images` text,
    `is_deleted` tinyint NOT NULL DEFAULT 0,
    `deleted_by` bigint DEFAULT NULL,
    `deleted_time` datetime DEFAULT NULL,
    `version` int NOT NULL DEFAULT 1,
    `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_work_order_batch` (`batch_no`),
    KEY `idx_work_order_production` (`production_date`, `shift_type`, `team_code`, `status`),
    KEY `idx_work_order_line` (`line_code`, `production_date`),
    KEY `idx_work_order_admin` (`is_deleted`, `production_date`, `team_code`, `shift_type`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci
  COMMENT='生产工单主表';

CREATE TABLE IF NOT EXISTS `work_order_task` (
    `id` bigint NOT NULL AUTO_INCREMENT,
    `work_order_id` bigint NOT NULL,
    `segment_code` varchar(50) NOT NULL,
    `segment_name` varchar(50) NOT NULL,
    `section_type_id` int NOT NULL,
    `page_path` varchar(200) NOT NULL,
    `required_count` int NOT NULL DEFAULT 1,
    `data_count` int NOT NULL DEFAULT 0,
    `assigned_team_code` varchar(10) NOT NULL,
    `assigned_shift_date` date NOT NULL,
    `assigned_shift_type` varchar(20) NOT NULL,
    `status` varchar(30) NOT NULL DEFAULT 'PENDING',
    `current_step` varchar(30) DEFAULT NULL,
    `operator_id` bigint DEFAULT NULL,
    `operator_time` datetime DEFAULT NULL,
    `section_leader_id` bigint DEFAULT NULL,
    `section_leader_time` datetime DEFAULT NULL,
    `follower_id` bigint DEFAULT NULL,
    `follower_time` datetime DEFAULT NULL,
    `workshop_verifier_id` bigint DEFAULT NULL,
    `workshop_time` datetime DEFAULT NULL,
    `version` int NOT NULL DEFAULT 1,
    `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_work_order_task_segment` (`work_order_id`, `segment_code`),
    KEY `idx_work_order_task_team` (`assigned_team_code`, `assigned_shift_date`, `assigned_shift_type`, `status`),
    KEY `idx_work_order_task_section` (`section_type_id`, `status`),
    CONSTRAINT `fk_work_order_task_order` FOREIGN KEY (`work_order_id`)
        REFERENCES `work_order` (`id`) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci
  COMMENT='工单岗位验证任务';

SET @task_data_count_exists = (
    SELECT COUNT(*)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'work_order_task'
      AND COLUMN_NAME = 'data_count'
);
SET @task_data_count_sql = IF(
    @task_data_count_exists = 0,
    'ALTER TABLE work_order_task ADD COLUMN data_count int NOT NULL DEFAULT 0 AFTER required_count',
    'SELECT 1'
);
PREPARE task_data_count_stmt FROM @task_data_count_sql;
EXECUTE task_data_count_stmt;
DEALLOCATE PREPARE task_data_count_stmt;

CREATE TABLE IF NOT EXISTS `verification_record` (
    `id` bigint NOT NULL AUTO_INCREMENT,
    `work_order_id` bigint NOT NULL,
    `task_id` bigint NOT NULL,
    `action_code` varchar(30) NOT NULL,
    `step_code` varchar(30) DEFAULT NULL,
    `operator_id` bigint NOT NULL,
    `operator_name` varchar(50) DEFAULT NULL,
    `team_code` varchar(10) DEFAULT NULL,
    `shift_date` date DEFAULT NULL,
    `shift_type` varchar(20) DEFAULT NULL,
    `result_json` longtext,
    `remark` varchar(500) DEFAULT NULL,
    `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_verification_record_task` (`task_id`, `create_time`),
    KEY `idx_verification_record_order` (`work_order_id`, `create_time`),
    CONSTRAINT `fk_verification_record_task` FOREIGN KEY (`task_id`)
        REFERENCES `work_order_task` (`id`) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci
  COMMENT='岗位验证动作历史';

CREATE TABLE IF NOT EXISTS `shift_handover` (
    `id` bigint NOT NULL AUTO_INCREMENT,
    `work_order_id` bigint NOT NULL,
    `from_team_code` varchar(10) NOT NULL,
    `to_team_code` varchar(10) NOT NULL,
    `from_shift_date` date NOT NULL,
    `from_shift_type` varchar(20) NOT NULL,
    `to_shift_date` date NOT NULL,
    `to_shift_type` varchar(20) NOT NULL,
    `status` varchar(30) NOT NULL DEFAULT 'WAITING_INCOMING_CONFIRM',
    `snapshot_json` longtext,
    `initiated_by` bigint NOT NULL,
    `initiated_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `confirmed_by` bigint DEFAULT NULL,
    `confirmed_time` datetime DEFAULT NULL,
    `remark` varchar(500) DEFAULT NULL,
    `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_shift_handover_order` (`work_order_id`, `status`),
    KEY `idx_shift_handover_incoming` (`to_team_code`, `to_shift_date`, `to_shift_type`, `status`),
    CONSTRAINT `fk_shift_handover_order` FOREIGN KEY (`work_order_id`)
        REFERENCES `work_order` (`id`) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci
  COMMENT='跨班次双确认交接单';

-- 将历史工单回填到新主表。
INSERT IGNORE INTO `work_order`
    (`id`, `batch_no`, `brand`, `line_code`, `production_date`, `shift_type`,
     `team_code`, `class_id`, `created_by`, `status`, `yield`, `number`,
     `remark`, `images`, `create_time`, `update_time`)
SELECT
    w.`id`,
    w.`batchNo`,
    COALESCE(w.`brand`, ''),
    COALESCE(w.`line`, ''),
    DATE(w.`create_time`),
    CASE WHEN TIME(w.`create_time`) < '16:00:00' THEN 'DAY' ELSE 'MID' END,
    CASE
        WHEN w.`classes` = '乙班' THEN 'YI'
        ELSE 'JIA'
    END,
    (SELECT MIN(uo.`org_id`)
       FROM `t_user_org` uo
      WHERE uo.`user_id` = w.`user_id`
        AND uo.`relation_type` = 'team'
        AND uo.`is_current` = 1),
    w.`user_id`,
    'IN_VERIFICATION',
    w.`yield`,
    w.`number`,
    w.`remark`,
    w.`images`,
    w.`create_time`,
    w.`create_time`
FROM `work` w
WHERE w.`batchNo` IS NOT NULL
  AND w.`batchNo` <> '';

-- 将历史验证数据中已出现的岗位回填成任务，避免历史批次在新页面完全不可见。
INSERT IGNORE INTO `work_order_task`
    (`work_order_id`, `segment_code`, `segment_name`, `section_type_id`,
     `page_path`, `required_count`, `data_count`, `assigned_team_code`,
     `assigned_shift_date`, `assigned_shift_type`, `status`,
     `current_step`, `operator_id`, `operator_time`, `version`)
SELECT
    wo.`id`,
    vs.`segment_code`,
    vs.`segment_name`,
    vs.`section_type_id`,
    vs.`page_path`,
    vs.`required_count`,
    COALESCE(vd.`data_count`, 0),
    wo.`team_code`,
    wo.`production_date`,
    wo.`shift_type`,
    CASE
        WHEN JSON_UNQUOTE(JSON_EXTRACT(vd.`verification_result`, '$.status')) = 'normal'
            THEN 'COMPLETED'
        WHEN JSON_UNQUOTE(JSON_EXTRACT(vd.`verification_result`, '$.status')) = 'workshop_validated'
            THEN 'WORKSHOP_VERIFIED'
        WHEN JSON_UNQUOTE(JSON_EXTRACT(vd.`verification_result`, '$.status')) = 'follower_validated'
            THEN 'FOLLOWER_VERIFIED'
        WHEN JSON_UNQUOTE(JSON_EXTRACT(vd.`verification_result`, '$.status')) = 'foreman_validated'
            THEN 'SECTION_APPROVED'
        ELSE 'OPERATOR_SUBMITTED'
    END,
    JSON_UNQUOTE(JSON_EXTRACT(vd.`verification_result`, '$.status')),
    vd.`operator_id`,
    vd.`verified_time`,
    1
FROM (
    SELECT vd1.*
    FROM `verification_data` vd1
    JOIN (
        SELECT `batch_id`, `segment`, MAX(`id`) AS max_id
        FROM `verification_data`
        GROUP BY `batch_id`, `segment`
    ) latest
      ON latest.`max_id` = vd1.`id`
) vd
JOIN `work_order` wo ON wo.`batch_no` = vd.`batch_id`
JOIN `verification_segment` vs ON vs.`segment_name` = vd.`segment`
WHERE vd.`batch_id` IS NOT NULL
  AND vd.`segment` IS NOT NULL;

-- 旧工单没有完整任务数据时，按统一岗位定义补齐待验证任务。
INSERT IGNORE INTO `work_order_task`
    (`work_order_id`, `segment_code`, `segment_name`, `section_type_id`,
     `page_path`, `required_count`, `data_count`, `assigned_team_code`,
     `assigned_shift_date`, `assigned_shift_type`, `status`,
     `current_step`, `version`)
SELECT
    wo.`id`,
    vs.`segment_code`,
    vs.`segment_name`,
    vs.`section_type_id`,
    vs.`page_path`,
    vs.`required_count`,
    0,
    wo.`team_code`,
    wo.`production_date`,
    wo.`shift_type`,
    'PENDING',
    'PENDING',
    1
FROM `work_order` wo
CROSS JOIN `verification_segment` vs
WHERE vs.`status` = 1;

-- 默认将管理组主任、副主任、工艺管理员配置为车间验证人；
-- 段长、跟班验证员按现有岗位名称和班组关系自动初始化，仍可通过 user_scope_role 调整。
INSERT IGNORE INTO `user_scope_role`
    (`user_id`, `role_code`, `scope_type`, `scope_id`, `is_active`)
SELECT DISTINCT uo.`user_id`, 'WORKSHOP_VERIFIER', 'WORKSHOP', 0, 1
FROM `t_user_org` uo
JOIN `t_org_role` r ON r.`id` = uo.`role_id`
WHERE uo.`relation_type` = 'management'
  AND uo.`is_current` = 1
  AND r.`role_code` IN ('DIRECTOR', 'DEPUTY_DIRECTOR', 'PROCESS_ADMIN');

INSERT IGNORE INTO `user_scope_role`
    (`user_id`, `role_code`, `scope_type`, `scope_id`, `is_active`)
SELECT DISTINCT up.`user_id`, 'SECTION_LEADER', 'SECTION', st.`id`, 1
FROM `t_user_post` up
JOIN `t_post` p ON p.`id` = up.`post_id`
JOIN `t_org` section_org ON section_org.`id` = p.`section_id`
JOIN `section_type` st ON st.`section_name` = section_org.`org_name`
WHERE up.`is_current` = 1
  AND p.`post_name` LIKE '%段长%';

INSERT IGNORE INTO `user_scope_role`
    (`user_id`, `role_code`, `scope_type`, `scope_id`, `is_active`)
SELECT DISTINCT up.`user_id`, 'FOLLOWER_VERIFIER', 'TEAM', team_org.`org_id`, 1
FROM `t_user_post` up
JOIN `t_post` p ON p.`id` = up.`post_id`
JOIN `t_user_org` team_org
  ON team_org.`user_id` = up.`user_id`
 AND team_org.`relation_type` = 'team'
 AND team_org.`is_current` = 1
WHERE up.`is_current` = 1
  AND (p.`post_name` LIKE '%跟班验证%' OR p.`post_name` = '丝库工/跟班验证员');
