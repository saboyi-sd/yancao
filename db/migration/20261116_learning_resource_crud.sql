SET @add_is_deleted = (
    SELECT IF(
        COUNT(*) = 0,
        'ALTER TABLE learning_resource ADD COLUMN is_deleted tinyint NOT NULL DEFAULT 0 COMMENT ''是否删除：0否 1是'' AFTER status',
        'SELECT 1'
    )
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'learning_resource'
      AND COLUMN_NAME = 'is_deleted'
);
PREPARE add_is_deleted_stmt FROM @add_is_deleted;
EXECUTE add_is_deleted_stmt;
DEALLOCATE PREPARE add_is_deleted_stmt;

SET @add_update_time = (
    SELECT IF(
        COUNT(*) = 0,
        'ALTER TABLE learning_resource ADD COLUMN update_time datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT ''更新时间'' AFTER create_time',
        'SELECT 1'
    )
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'learning_resource'
      AND COLUMN_NAME = 'update_time'
);
PREPARE add_update_time_stmt FROM @add_update_time;
EXECUTE add_update_time_stmt;
DEALLOCATE PREPARE add_update_time_stmt;

SET @add_learning_resource_index = (
    SELECT IF(
        COUNT(*) = 0,
        'CREATE INDEX idx_learning_resource_category_status ON learning_resource (category_id, status, is_deleted)',
        'SELECT 1'
    )
    FROM information_schema.STATISTICS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'learning_resource'
      AND INDEX_NAME = 'idx_learning_resource_category_status'
);
PREPARE add_learning_resource_index_stmt FROM @add_learning_resource_index;
EXECUTE add_learning_resource_index_stmt;
DEALLOCATE PREPARE add_learning_resource_index_stmt;
