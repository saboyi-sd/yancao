-- 管理后台工单 CRUD 增量迁移
-- 适用于已经执行过 20261116_workflow_v3_consolidated.sql 的数据库。

SET @work_order_is_deleted_exists = (
    SELECT COUNT(*)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'work_order'
      AND COLUMN_NAME = 'is_deleted'
);
SET @work_order_is_deleted_sql = IF(
    @work_order_is_deleted_exists = 0,
    'ALTER TABLE work_order ADD COLUMN is_deleted tinyint NOT NULL DEFAULT 0 AFTER images',
    'SELECT 1'
);
PREPARE work_order_is_deleted_stmt FROM @work_order_is_deleted_sql;
EXECUTE work_order_is_deleted_stmt;
DEALLOCATE PREPARE work_order_is_deleted_stmt;

SET @work_order_deleted_by_exists = (
    SELECT COUNT(*)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'work_order'
      AND COLUMN_NAME = 'deleted_by'
);
SET @work_order_deleted_by_sql = IF(
    @work_order_deleted_by_exists = 0,
    'ALTER TABLE work_order ADD COLUMN deleted_by bigint DEFAULT NULL AFTER is_deleted',
    'SELECT 1'
);
PREPARE work_order_deleted_by_stmt FROM @work_order_deleted_by_sql;
EXECUTE work_order_deleted_by_stmt;
DEALLOCATE PREPARE work_order_deleted_by_stmt;

SET @work_order_deleted_time_exists = (
    SELECT COUNT(*)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'work_order'
      AND COLUMN_NAME = 'deleted_time'
);
SET @work_order_deleted_time_sql = IF(
    @work_order_deleted_time_exists = 0,
    'ALTER TABLE work_order ADD COLUMN deleted_time datetime DEFAULT NULL AFTER deleted_by',
    'SELECT 1'
);
PREPARE work_order_deleted_time_stmt FROM @work_order_deleted_time_sql;
EXECUTE work_order_deleted_time_stmt;
DEALLOCATE PREPARE work_order_deleted_time_stmt;

SET @work_order_admin_index_exists = (
    SELECT COUNT(*)
    FROM information_schema.STATISTICS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'work_order'
      AND INDEX_NAME = 'idx_work_order_admin'
);
SET @work_order_admin_index_sql = IF(
    @work_order_admin_index_exists = 0,
    'ALTER TABLE work_order ADD KEY idx_work_order_admin (is_deleted, production_date, team_code, shift_type)',
    'SELECT 1'
);
PREPARE work_order_admin_index_stmt FROM @work_order_admin_index_sql;
EXECUTE work_order_admin_index_stmt;
DEALLOCATE PREPARE work_order_admin_index_stmt;
