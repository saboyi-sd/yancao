-- 工单流程 v3 迁移后校验
-- 只读脚本。

SELECT 'v3_tables' AS check_item, COUNT(*) AS actual, 8 AS expected
FROM information_schema.TABLES
WHERE TABLE_SCHEMA = DATABASE()
  AND TABLE_NAME IN (
      'shift_definition',
      'verification_segment',
      'user_scope_role',
      'verification_step_config',
      'work_order',
      'work_order_task',
      'verification_record',
      'shift_handover'
  );

SELECT 'work_order_task.data_count' AS check_item, COUNT(*) AS actual, 1 AS expected
FROM information_schema.COLUMNS
WHERE TABLE_SCHEMA = DATABASE()
  AND TABLE_NAME = 'work_order_task'
  AND COLUMN_NAME = 'data_count';

SELECT 'verification_segments' AS check_item, COUNT(*) AS actual, 19 AS expected
FROM verification_segment
WHERE status = 1;

SELECT 'verification_steps' AS check_item, COUNT(*) AS actual, 3 AS expected
FROM verification_step_config
WHERE status = 1;

SELECT
    COUNT(*) AS work_order_count,
    COUNT(DISTINCT batch_no) AS distinct_batch_count
FROM work_order;

SELECT work_order_id, COUNT(*) AS task_count
FROM work_order_task
GROUP BY work_order_id
ORDER BY work_order_id;

SELECT role_code, scope_type, COUNT(*) AS assignment_count
FROM user_scope_role
WHERE is_active = 1
GROUP BY role_code, scope_type
ORDER BY role_code, scope_type;

SELECT shift_type, shift_name, start_time, end_time, cross_day
FROM shift_definition
ORDER BY sort;
