-- 等级试卷：同一等级可以同时有「逐题卷」和「图片卷」
-- 将原来的 level 唯一键替换为 (level, paper_type) 唯一键，脚本可重复执行
DROP PROCEDURE IF EXISTS sp_exam_paper_index;
DELIMITER $$
CREATE PROCEDURE sp_exam_paper_index()
BEGIN
    IF EXISTS (SELECT 1 FROM information_schema.statistics
               WHERE table_schema = DATABASE() AND table_name = 'exam_paper'
                 AND index_name = 'uk_exam_paper_level') THEN
        ALTER TABLE exam_paper DROP INDEX uk_exam_paper_level;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.statistics
                   WHERE table_schema = DATABASE() AND table_name = 'exam_paper'
                     AND index_name = 'uk_exam_paper_level_type') THEN
        ALTER TABLE exam_paper ADD UNIQUE KEY uk_exam_paper_level_type (level, paper_type);
    END IF;
END$$
DELIMITER ;
CALL sp_exam_paper_index();
DROP PROCEDURE sp_exam_paper_index;
