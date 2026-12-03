-- 工单流程 v3 迁移前检查
-- 本脚本只读，不修改数据。

SELECT 'required_work_table' AS check_item, COUNT(*) AS found
FROM information_schema.TABLES
WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'work';

SELECT 'required_verification_table' AS check_item, COUNT(*) AS found
FROM information_schema.TABLES
WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'verification_data';

SELECT 'required_personnel_tables' AS check_item, COUNT(*) AS found
FROM information_schema.TABLES
WHERE TABLE_SCHEMA = DATABASE()
  AND TABLE_NAME IN ('t_user', 't_org', 't_org_role', 't_user_org', 't_user_post', 't_post');

SELECT 'required_section_type' AS check_item, COUNT(*) AS found
FROM information_schema.TABLES
WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'section_type';

-- 目标库中的历史工单批次号如重复，会阻止 work_order 唯一索引回填。
SELECT batchNo, COUNT(*) AS duplicate_count
FROM work
WHERE batchNo IS NOT NULL
  AND batchNo <> ''
GROUP BY batchNo
HAVING COUNT(*) > 1
ORDER BY duplicate_count DESC, batchNo;

-- 目标库如已经存在部分新表，这里可以提前看出。
SELECT TABLE_NAME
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
  )
ORDER BY TABLE_NAME;
