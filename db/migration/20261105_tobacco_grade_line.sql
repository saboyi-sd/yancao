-- 牌号与生产线的多对多关系。
-- 执行目标：yancao

SET NAMES utf8mb4;

CREATE TABLE IF NOT EXISTS `tobacco_grade_line` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `grade_id` BIGINT NOT NULL,
    `line_code` VARCHAR(30) NOT NULL,
    `status` TINYINT NOT NULL DEFAULT 1,
    `sort` INT NOT NULL DEFAULT 0,
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_grade_line` (`grade_id`, `line_code`),
    KEY `idx_grade_line_code` (`line_code`, `status`),
    CONSTRAINT `fk_grade_line_grade`
        FOREIGN KEY (`grade_id`) REFERENCES `tobacco_grade_table` (`id`)
        ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT `chk_grade_line_code`
        CHECK (`line_code` IN ('LEAF_A', 'LEAF_B', 'SILK_A', 'SILK_B_C')),
    CONSTRAINT `chk_grade_line_status`
        CHECK (`status` IN (0, 1))
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
  COMMENT = '牌号适用生产线';

INSERT IGNORE INTO `tobacco_grade_line` (`grade_id`, `line_code`, `sort`)
SELECT `id`, 'LEAF_A', 10
FROM `tobacco_grade_table`
WHERE `grade_name` = '兰州（硬珍品）';

INSERT IGNORE INTO `tobacco_grade_line` (`grade_id`, `line_code`, `sort`)
SELECT `id`, 'LEAF_B', 20
FROM `tobacco_grade_table`
WHERE `grade_name` <> '兰州（硬珍品）';
