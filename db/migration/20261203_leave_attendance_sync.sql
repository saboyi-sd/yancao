-- 请假审批与考勤同步 V1
-- 班长审批通过即同步考勤；主任驳回时依据来源和备份字段回滚。

SET @ddl = (
    SELECT IF(COUNT(*) = 0,
        'ALTER TABLE attendance_day ADD COLUMN leave_apply_id BIGINT NULL AFTER updated_by',
        'SELECT 1')
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'attendance_day'
      AND COLUMN_NAME = 'leave_apply_id'
);
PREPARE leave_sync_stmt FROM @ddl;
EXECUTE leave_sync_stmt;
DEALLOCATE PREPARE leave_sync_stmt;

SET @ddl = (
    SELECT IF(COUNT(*) = 0,
        'ALTER TABLE attendance_day ADD COLUMN previous_work_status VARCHAR(20) NULL AFTER leave_apply_id',
        'SELECT 1')
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'attendance_day'
      AND COLUMN_NAME = 'previous_work_status'
);
PREPARE leave_sync_stmt FROM @ddl;
EXECUTE leave_sync_stmt;
DEALLOCATE PREPARE leave_sync_stmt;

SET @ddl = (
    SELECT IF(COUNT(*) = 0,
        'ALTER TABLE attendance_day ADD COLUMN previous_attendance_days DECIMAL(4,2) NULL AFTER previous_work_status',
        'SELECT 1')
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'attendance_day'
      AND COLUMN_NAME = 'previous_attendance_days'
);
PREPARE leave_sync_stmt FROM @ddl;
EXECUTE leave_sync_stmt;
DEALLOCATE PREPARE leave_sync_stmt;

SET @ddl = (
    SELECT IF(COUNT(*) = 0,
        'ALTER TABLE attendance_day ADD COLUMN previous_remark VARCHAR(255) NULL AFTER previous_attendance_days',
        'SELECT 1')
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'attendance_day'
      AND COLUMN_NAME = 'previous_remark'
);
PREPARE leave_sync_stmt FROM @ddl;
EXECUTE leave_sync_stmt;
DEALLOCATE PREPARE leave_sync_stmt;

SET @ddl = (
    SELECT IF(COUNT(*) = 0,
        'ALTER TABLE attendance_event ADD COLUMN leave_apply_id BIGINT NULL AFTER attendance_day_id',
        'SELECT 1')
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'attendance_event'
      AND COLUMN_NAME = 'leave_apply_id'
);
PREPARE leave_sync_stmt FROM @ddl;
EXECUTE leave_sync_stmt;
DEALLOCATE PREPARE leave_sync_stmt;
