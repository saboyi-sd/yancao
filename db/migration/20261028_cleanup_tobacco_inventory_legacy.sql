-- 清理无法确定班别的膨化烟丝旧记录。
-- 执行目标：yancao

SET NAMES utf8mb4;

DELETE FROM `tobacco_inventory`
WHERE `class_id` IS NULL;
