-- 等级考试试卷表（一级~五级）
-- paper_type = QUESTION：用题库中该等级的题目自动组卷，逐题作答
-- paper_type = IMAGE   ：上传整张试卷图片，考生看图按题号选择答案，后端判分
CREATE TABLE IF NOT EXISTS exam_paper (
    id             BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    title          VARCHAR(100) NOT NULL COMMENT '试卷名称',
    level          TINYINT      NOT NULL COMMENT '等级 1~5',
    paper_type     VARCHAR(20)  NOT NULL DEFAULT 'QUESTION' COMMENT 'QUESTION=题库逐题组卷 IMAGE=试卷图片',
    image_url      VARCHAR(500)          DEFAULT NULL COMMENT '试卷图片地址（IMAGE类型）',
    answer_key     TEXT                  DEFAULT NULL COMMENT '图片试卷答案，格式 1:A,2:B,3:C',
    question_count INT          NOT NULL DEFAULT 0 COMMENT '题目数量（IMAGE类型使用）',
    pass_score     INT          NOT NULL DEFAULT 60 COMMENT '合格分',
    status         TINYINT      NOT NULL DEFAULT 1 COMMENT '1启用 0停用',
    create_time    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_exam_paper_level_type (level, paper_type)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='等级考试试卷';

-- 默认给每个等级建立一张“题库逐题组卷”的试卷，保证原有功能不变
-- 同一等级可以再新增一张 IMAGE（试卷图片）试卷，两者同时展示
INSERT IGNORE INTO exam_paper (title, level, paper_type, question_count, pass_score, status) VALUES
    ('一级考试', 1, 'QUESTION', 0, 60, 1),
    ('二级考试', 2, 'QUESTION', 0, 60, 1),
    ('三级考试', 3, 'QUESTION', 0, 60, 1),
    ('四级考试', 4, 'QUESTION', 0, 60, 1),
    ('五级考试', 5, 'QUESTION', 0, 60, 1);
