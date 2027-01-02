-- 回退烟丝管理：接收登记 / 掺兑记录 / 逐箱明细
-- 脚本可重复执行

CREATE TABLE IF NOT EXISTS return_tobacco (
    id                BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    kind              VARCHAR(20)  NOT NULL COMMENT '类型：receive 接收 / blend 掺兑',
    batch_id          VARCHAR(255) DEFAULT NULL COMMENT '接收批次号；掺兑时为掺入批次号(逗号分隔)',
    brand_id          VARCHAR(64)  DEFAULT NULL COMMENT '牌号ID(对应 tobacco_grade_table.batch_number)',
    brand_name        VARCHAR(128) DEFAULT NULL COMMENT '牌号名称',
    box_type          VARCHAR(16)  DEFAULT NULL COMMENT '类别：木箱/纸箱',
    total_count       INT          DEFAULT 0 COMMENT '总数量(箱数)',
    total_weight      DECIMAL(12, 2) DEFAULT 0.00 COMMENT '总重量(kg)',
    return_date       DATE         DEFAULT NULL COMMENT '退库日期',
    expire_date       DATE         DEFAULT NULL COMMENT '过期日期',
    shift_type        VARCHAR(16)  DEFAULT NULL COMMENT '班次',
    target_brand_id   VARCHAR(64)  DEFAULT NULL COMMENT '掺兑目标牌号ID',
    target_brand_name VARCHAR(128) DEFAULT NULL COMMENT '掺兑目标牌号名称',
    target_batch_id   VARCHAR(64)  DEFAULT NULL COMMENT '掺兑目标批次号',
    remark            VARCHAR(255) DEFAULT NULL COMMENT '备注',
    operator          VARCHAR(64)  DEFAULT NULL COMMENT '操作人',
    is_deleted        TINYINT      NOT NULL DEFAULT 0 COMMENT '是否删除：0否 1是',
    create_time       DATETIME     DEFAULT CURRENT_TIMESTAMP,
    update_time       DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_rt_kind (kind),
    KEY idx_rt_brand (brand_id, box_type),
    KEY idx_rt_batch (batch_id),
    KEY idx_rt_create (create_time)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT '回退烟丝记录';

CREATE TABLE IF NOT EXISTS return_tobacco_box (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    record_id   BIGINT       NOT NULL COMMENT '回退烟丝记录ID',
    batch_id    VARCHAR(64)  DEFAULT NULL COMMENT '批次号',
    box_no      VARCHAR(64)  DEFAULT NULL COMMENT '箱号 / 第几箱',
    weight      DECIMAL(12, 2) DEFAULT 0.00 COMMENT '重量(kg)',
    is_deleted  TINYINT      NOT NULL DEFAULT 0 COMMENT '是否删除：0否 1是',
    create_time DATETIME     DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_rtb_record (record_id),
    KEY idx_rtb_batch_box (batch_id, box_no)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT '回退烟丝逐箱明细';

-- 兼容处理：早期接收记录若未录每箱明细，按总数量补 1..N 箱（重量均分），保证该批次可在掺兑时被查到
-- 脚本可重复执行，只补没有箱明细的接收记录
INSERT INTO return_tobacco_box (record_id, batch_id, box_no, weight, is_deleted, create_time)
SELECT r.id,
       r.batch_id,
       CAST(seq.n AS CHAR),
       ROUND(IFNULL(r.total_weight, 0) / GREATEST(IFNULL(r.total_count, 1), 1), 2),
       0,
       NOW()
FROM return_tobacco r
JOIN (
    SELECT 1 AS n UNION ALL SELECT 2 UNION ALL SELECT 3 UNION ALL SELECT 4 UNION ALL SELECT 5
    UNION ALL SELECT 6 UNION ALL SELECT 7 UNION ALL SELECT 8 UNION ALL SELECT 9 UNION ALL SELECT 10
    UNION ALL SELECT 11 UNION ALL SELECT 12 UNION ALL SELECT 13 UNION ALL SELECT 14 UNION ALL SELECT 15
    UNION ALL SELECT 16 UNION ALL SELECT 17 UNION ALL SELECT 18 UNION ALL SELECT 19 UNION ALL SELECT 20
    UNION ALL SELECT 21 UNION ALL SELECT 22 UNION ALL SELECT 23 UNION ALL SELECT 24 UNION ALL SELECT 25
    UNION ALL SELECT 26 UNION ALL SELECT 27 UNION ALL SELECT 28 UNION ALL SELECT 29 UNION ALL SELECT 30
    UNION ALL SELECT 31 UNION ALL SELECT 32 UNION ALL SELECT 33 UNION ALL SELECT 34 UNION ALL SELECT 35
    UNION ALL SELECT 36 UNION ALL SELECT 37 UNION ALL SELECT 38 UNION ALL SELECT 39 UNION ALL SELECT 40
    UNION ALL SELECT 41 UNION ALL SELECT 42 UNION ALL SELECT 43 UNION ALL SELECT 44 UNION ALL SELECT 45
    UNION ALL SELECT 46 UNION ALL SELECT 47 UNION ALL SELECT 48 UNION ALL SELECT 49 UNION ALL SELECT 50
) seq ON seq.n <= GREATEST(IFNULL(r.total_count, 1), 1)
WHERE r.kind = 'receive'
  AND r.is_deleted = 0
  AND NOT EXISTS (
      SELECT 1 FROM return_tobacco_box b
      WHERE b.record_id = r.id AND b.is_deleted = 0
  );
