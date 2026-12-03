-- 岗位线别适用范围迁移
-- SPECIFIC：必须绑定具体线别；ALL：公共岗位，不分 A/B 线。

SET @post_line_scope_exists = (
    SELECT COUNT(*)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 't_post'
      AND COLUMN_NAME = 'line_scope'
);
SET @post_line_scope_sql = IF(
    @post_line_scope_exists = 0,
    'ALTER TABLE t_post ADD COLUMN line_scope varchar(20) NOT NULL DEFAULT ''SPECIFIC'' AFTER post_name',
    'SELECT 1'
);
PREPARE post_line_scope_stmt FROM @post_line_scope_sql;
EXECUTE post_line_scope_stmt;
DEALLOCATE PREPARE post_line_scope_stmt;

UPDATE t_post
SET line_scope = 'ALL'
WHERE post_name IN ('预混柜', '储叶柜', '混丝柜', '丝库', '膨化烟丝掺兑');

INSERT INTO t_post (post_code, post_name, line_scope, section_id, status)
SELECT CONCAT('POST_', UUID()), seed.post_name, 'ALL', section_org.id, 1
FROM t_org section_org
JOIN (
    SELECT '预混柜' AS post_name, '储叶加料段' AS section_name
    UNION ALL SELECT '储叶柜', '储叶加料段'
    UNION ALL SELECT '混丝柜', '掺配加香段'
    UNION ALL SELECT '丝库', '掺配加香段'
    UNION ALL SELECT '膨化烟丝掺兑', '掺配加香段'
) seed ON seed.section_name = section_org.org_name
WHERE section_org.org_type = 'section'
  AND section_org.status = 1
ON DUPLICATE KEY UPDATE
    line_scope = 'ALL',
    status = 1;

-- 公共岗位如历史存在同岗位 A/B 两条关系，保留较早一条。
DELETE duplicate_post
FROM t_user_post duplicate_post
JOIN t_user_post keep_post
  ON keep_post.user_id = duplicate_post.user_id
 AND keep_post.post_id = duplicate_post.post_id
 AND keep_post.is_current = 1
 AND duplicate_post.is_current = 1
 AND keep_post.id < duplicate_post.id
JOIN t_post post ON post.id = duplicate_post.post_id
WHERE post.line_scope = 'ALL';

UPDATE t_user_post user_post
JOIN t_post post ON post.id = user_post.post_id
SET user_post.line_code = NULL
WHERE post.line_scope = 'ALL'
  AND user_post.is_current = 1;
