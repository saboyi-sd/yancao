-- 残烟丝批次号允许重复，内部操作记录仍通过 dottle_batch.id 关联。
-- 本脚本可重复执行。

SET @schema_name = DATABASE();

SET @drop_unique_batch_id_sql = (
    SELECT IF(
        COUNT(*) > 0,
        'ALTER TABLE `dottle_batch` DROP INDEX `uk_batch_id`',
        'SELECT 1'
    )
    FROM information_schema.statistics
    WHERE table_schema = @schema_name
      AND table_name = 'dottle_batch'
      AND index_name = 'uk_batch_id'
);

PREPARE drop_unique_batch_id_stmt FROM @drop_unique_batch_id_sql;
EXECUTE drop_unique_batch_id_stmt;
DEALLOCATE PREPARE drop_unique_batch_id_stmt;

SET @add_batch_id_index_sql = (
    SELECT IF(
        COUNT(*) = 0,
        'ALTER TABLE `dottle_batch` ADD INDEX `idx_batch_id` (`batch_id`)',
        'SELECT 1'
    )
    FROM information_schema.statistics
    WHERE table_schema = @schema_name
      AND table_name = 'dottle_batch'
      AND index_name = 'idx_batch_id'
);

PREPARE add_batch_id_index_stmt FROM @add_batch_id_index_sql;
EXECUTE add_batch_id_index_stmt;
DEALLOCATE PREPARE add_batch_id_index_stmt;
