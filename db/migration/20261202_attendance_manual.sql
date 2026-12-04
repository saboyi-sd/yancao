-- 班长手工考勤 V1
-- 用户确认历史考勤均为测试数据，因此直接重建考勤表。
-- 人员、组织、排班和请假表不在本脚本清理范围内。

SET NAMES utf8mb4;

DROP TABLE IF EXISTS `attendance_month_summary`;
DROP TABLE IF EXISTS `attendance_event`;
DROP TABLE IF EXISTS `attendance_day`;

CREATE TABLE `attendance_day` (
    `id` bigint NOT NULL AUTO_INCREMENT,
    `user_id` bigint NOT NULL,
    `user_name` varchar(50) NOT NULL,
    `team_id` bigint NOT NULL COMMENT '所属班组ID，对应t_org.org_type=team',
    `group_name` varchar(50) NOT NULL COMMENT '班组名称快照',
    `attendance_date` date NOT NULL,
    `shift_type` varchar(20) NOT NULL COMMENT 'DAY-白班 / MID-中班 / NIGHT-夜班',
    `work_status` varchar(20) NOT NULL COMMENT 'WORK/DUTY/LEAVE',
    `attendance_days` decimal(4,2) NOT NULL DEFAULT 1.00 COMMENT '折算出勤天数：1.00/0.50/0.00',
    `remark` varchar(255) DEFAULT NULL,
    `create_by` bigint NOT NULL,
    `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_by` bigint DEFAULT NULL,
    `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `leave_apply_id` bigint DEFAULT NULL COMMENT '来源请假申请ID',
    `previous_work_status` varchar(20) DEFAULT NULL COMMENT '同步请假前的工作状态',
    `previous_attendance_days` decimal(4,2) DEFAULT NULL COMMENT '同步请假前的出勤天数',
    `previous_remark` varchar(255) DEFAULT NULL COMMENT '同步请假前的备注',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_attendance_user_date` (`user_id`, `attendance_date`),
    KEY `idx_attendance_team_date` (`team_id`, `attendance_date`),
    KEY `idx_attendance_user_date` (`user_id`, `attendance_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci
  COMMENT='班长手工日考勤';

CREATE TABLE `attendance_event` (
    `id` bigint NOT NULL AUTO_INCREMENT,
    `attendance_day_id` bigint DEFAULT NULL COMMENT '可选关联日考勤',
    `leave_apply_id` bigint DEFAULT NULL COMMENT '来源请假申请ID',
    `user_id` bigint NOT NULL,
    `user_name` varchar(50) NOT NULL,
    `team_id` bigint NOT NULL,
    `group_name` varchar(50) NOT NULL COMMENT '班组名称快照',
    `attendance_date` date NOT NULL COMMENT '班次所属日期',
    `shift_type` varchar(20) NOT NULL COMMENT 'DAY/MID/NIGHT',
    `event_type` varchar(30) NOT NULL COMMENT 'EXTEND/TEMP_LEAVE/VACATION',
    `start_time` datetime NOT NULL,
    `end_time` datetime NOT NULL,
    `duration_hours` decimal(6,2) NOT NULL,
    `remark` varchar(255) DEFAULT NULL,
    `create_by` bigint NOT NULL,
    `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_by` bigint DEFAULT NULL,
    `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `void_flag` tinyint NOT NULL DEFAULT 0 COMMENT '0正常/1作废',
    PRIMARY KEY (`id`),
    KEY `idx_attendance_event_team_date` (`team_id`, `attendance_date`, `event_type`),
    KEY `idx_attendance_event_user_date` (`user_id`, `attendance_date`),
    KEY `idx_attendance_event_day` (`attendance_day_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci
  COMMENT='延点、离岗、请假附加明细';

CREATE TABLE `attendance_month_summary` (
    `id` bigint NOT NULL AUTO_INCREMENT,
    `user_id` bigint NOT NULL,
    `user_name` varchar(50) NOT NULL,
    `team_id` bigint NOT NULL,
    `group_name` varchar(50) NOT NULL,
    `year_months` char(7) NOT NULL COMMENT 'yyyy-MM',
    `work_days` decimal(6,2) NOT NULL DEFAULT 0.00 COMMENT '总出勤折算天数',
    `day_shift_days` decimal(6,2) NOT NULL DEFAULT 0.00 COMMENT '白班折算天数',
    `middle_shift_days` decimal(6,2) NOT NULL DEFAULT 0.00 COMMENT '中班折算天数，包含夜班',
    `extend_hours` decimal(6,2) NOT NULL DEFAULT 0.00 COMMENT '延点小时',
    `leave_hours` decimal(6,2) NOT NULL DEFAULT 0.00 COMMENT '离岗小时',
    `vacation_hours` decimal(6,2) NOT NULL DEFAULT 0.00 COMMENT '请假小时',
    `net_hours` decimal(6,2) NOT NULL DEFAULT 0.00 COMMENT '延点小时-离岗小时',
    `carry_over_hours` decimal(6,2) NOT NULL DEFAULT 0.00 COMMENT '结转小时',
    `settle_flag` tinyint NOT NULL DEFAULT 0 COMMENT '0未结算/1已结算',
    `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_attendance_month_user_team` (`user_id`, `team_id`, `year_months`),
    KEY `idx_attendance_month_team` (`team_id`, `year_months`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci
  COMMENT='月度考勤汇总';
