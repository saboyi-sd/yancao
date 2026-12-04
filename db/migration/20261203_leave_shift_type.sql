-- 请假单增加班次字段，兼容Spring SQL初始化并支持重复执行。
SET @ddl = (
    SELECT IF(COUNT(*) = 0,
        'ALTER TABLE attendance_leave_apply ADD COLUMN leave_shift_type VARCHAR(20) NOT NULL DEFAULT ''DAY'' AFTER group_name',
        'SELECT 1')
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'attendance_leave_apply'
      AND COLUMN_NAME = 'leave_shift_type'
);
PREPARE leave_shift_stmt FROM @ddl;
EXECUTE leave_shift_stmt;
DEALLOCATE PREPARE leave_shift_stmt;
