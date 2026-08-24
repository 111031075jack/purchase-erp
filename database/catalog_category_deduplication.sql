-- ============================================================
-- 分類去重與有效組合整理（MySQL 8+）
-- 執行一次。執行前建議先備份 purchase_erp。
-- ============================================================

DROP TEMPORARY TABLE IF EXISTS existing_category_codes;
DROP TEMPORARY TABLE IF EXISTS canonical_category_ids;

CREATE TEMPORARY TABLE canonical_category_ids AS
SELECT category_level, category_code, MIN(id) AS canonical_id
FROM product_categories
GROUP BY category_level, category_code;

-- 先保存目前商品實際使用過的代碼組合。
CREATE TEMPORARY TABLE existing_category_codes AS
SELECT DISTINCT
    one_value.category_code AS level_one_code,
    two_value.category_code AS level_two_code,
    three_value.category_code AS level_three_code
FROM catalog_items item
JOIN product_categories one_value ON one_value.id=item.category_level_one_id
JOIN product_categories two_value ON two_value.id=item.category_level_two_id
JOIN product_categories three_value ON three_value.id=item.category_level_three_id;

-- 移除原本要求中、小分類必須直接綁定單一父分類的限制。
SET @drop_parent_check = IF(
 (SELECT COUNT(*) FROM information_schema.table_constraints
  WHERE constraint_schema=DATABASE() AND table_name='product_categories'
    AND constraint_name='ck_product_categories_parent') > 0,
 'ALTER TABLE product_categories DROP CHECK ck_product_categories_parent',
 'SELECT 1');
PREPARE statement_to_run FROM @drop_parent_check;
EXECUTE statement_to_run;
DEALLOCATE PREPARE statement_to_run;

-- 必須在清除 parent_id 前移除舊索引，否則重複代碼會先撞到 parent_key=0。
SET @drop_old_category_index = IF(
 (SELECT COUNT(*) FROM information_schema.statistics
  WHERE table_schema=DATABASE() AND table_name='product_categories'
    AND index_name='uk_product_categories_path') > 0,
 'ALTER TABLE product_categories DROP INDEX uk_product_categories_path',
 'SELECT 1');
PREPARE statement_to_run FROM @drop_old_category_index;
EXECUTE statement_to_run;
DEALLOCATE PREPARE statement_to_run;

UPDATE catalog_items item
JOIN product_categories old_value ON old_value.id=item.category_level_one_id
JOIN canonical_category_ids canonical
  ON canonical.category_level=1 AND canonical.category_code=old_value.category_code
SET item.category_level_one_id=canonical.canonical_id;

UPDATE catalog_items item
JOIN product_categories old_value ON old_value.id=item.category_level_two_id
JOIN canonical_category_ids canonical
  ON canonical.category_level=2 AND canonical.category_code=old_value.category_code
SET item.category_level_two_id=canonical.canonical_id;

UPDATE catalog_items item
JOIN product_categories old_value ON old_value.id=item.category_level_three_id
JOIN canonical_category_ids canonical
  ON canonical.category_level=3 AND canonical.category_code=old_value.category_code
SET item.category_level_three_id=canonical.canonical_id;

UPDATE product_categories SET parent_id=NULL WHERE category_level IN (2,3);

DELETE duplicate_value
FROM product_categories duplicate_value
JOIN canonical_category_ids canonical
  ON canonical.category_level=duplicate_value.category_level
 AND canonical.category_code=duplicate_value.category_code
WHERE duplicate_value.id<>canonical.canonical_id;

SET @add_new_category_index = IF(
 (SELECT COUNT(*) FROM information_schema.statistics
  WHERE table_schema=DATABASE() AND table_name='product_categories'
    AND index_name='uk_product_categories_level_code') = 0,
 'ALTER TABLE product_categories ADD UNIQUE KEY uk_product_categories_level_code (category_level, category_code)',
 'SELECT 1');
PREPARE statement_to_run FROM @add_new_category_index;
EXECUTE statement_to_run;
DEALLOCATE PREPARE statement_to_run;

CREATE TABLE IF NOT EXISTS catalog_category_paths (
    id BIGINT NOT NULL AUTO_INCREMENT,
    level_one_id BIGINT NOT NULL,
    level_two_id BIGINT NOT NULL,
    level_three_id BIGINT NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_catalog_category_paths
        (level_one_id,level_two_id,level_three_id),
    KEY idx_category_paths_two (level_two_id),
    KEY idx_category_paths_three (level_three_id),
    CONSTRAINT fk_category_paths_one FOREIGN KEY(level_one_id)
        REFERENCES product_categories(id),
    CONSTRAINT fk_category_paths_two FOREIGN KEY(level_two_id)
        REFERENCES product_categories(id),
    CONSTRAINT fk_category_paths_three FOREIGN KEY(level_three_id)
        REFERENCES product_categories(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

INSERT INTO catalog_category_paths(level_one_id,level_two_id,level_three_id)
SELECT one_value.id,two_value.id,three_value.id
FROM existing_category_codes codes
JOIN product_categories one_value
  ON one_value.category_level=1 AND one_value.category_code=codes.level_one_code
JOIN product_categories two_value
  ON two_value.category_level=2 AND two_value.category_code=codes.level_two_code
JOIN product_categories three_value
  ON three_value.category_level=3 AND three_value.category_code=codes.level_three_code
ON DUPLICATE KEY UPDATE active=TRUE;

DROP TEMPORARY TABLE existing_category_codes;
DROP TEMPORARY TABLE canonical_category_ids;
