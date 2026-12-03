INSERT INTO learning_category
    (category_code, category_name, sort, status)
VALUES
    ('GONGYI', '工艺学习', 4, 1)
ON DUPLICATE KEY UPDATE
    category_name = VALUES(category_name),
    sort = VALUES(sort),
    status = VALUES(status);

UPDATE learning_resource resource
JOIN learning_category legacy_category
    ON resource.category_id = legacy_category.id
SET resource.category_id = (
    SELECT canonical_category.id
    FROM learning_category canonical_category
    WHERE canonical_category.category_code = 'GONGYI'
)
WHERE legacy_category.category_code = 'PROCESS_STUDY';

DELETE FROM learning_category
WHERE category_code = 'PROCESS_STUDY'
  AND id <> (
      SELECT canonical_id
      FROM (
          SELECT id AS canonical_id
          FROM learning_category
          WHERE category_code = 'GONGYI'
      ) canonical_category
  );
