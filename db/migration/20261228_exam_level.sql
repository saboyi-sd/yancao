-- 题库增加“等级”字段，用于一级~五级初级工考试试卷
-- 等级：0通用（不限） 1一级 2二级 3三级 4四级 5五级

SET @add_level = (
    SELECT IF(
        COUNT(*) = 0,
        'ALTER TABLE exam_question ADD COLUMN level tinyint NOT NULL DEFAULT 0 COMMENT ''等级：0通用 1~5级'' AFTER category',
        'SELECT 1'
    )
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'exam_question'
      AND COLUMN_NAME = 'level'
);
PREPARE add_level_stmt FROM @add_level;
EXECUTE add_level_stmt;
DEALLOCATE PREPARE add_level_stmt;

SET @add_level_index = (
    SELECT IF(
        COUNT(*) = 0,
        'CREATE INDEX idx_exam_question_level ON exam_question (level, status, is_deleted)',
        'SELECT 1'
    )
    FROM information_schema.STATISTICS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'exam_question'
      AND INDEX_NAME = 'idx_exam_question_level'
);
PREPARE add_level_index_stmt FROM @add_level_index;
EXECUTE add_level_index_stmt;
DEALLOCATE PREPARE add_level_index_stmt;

-- 已有题目按难度打散分配到 1~5 级（仅处理还未设置等级的题目）
UPDATE exam_question
SET level = 1 + MOD(id - 1, 5)
WHERE level = 0 AND is_deleted = 0;
