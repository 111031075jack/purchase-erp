-- 將舊 MES「大分類代碼重複填入中分類」正規化為未細分。
-- 已確認範圍：A001/A001、A003/A003、A008/A008。執行一次。

UPDATE catalog_items item
JOIN product_categories level_one ON level_one.id=item.category_level_one_id
JOIN product_categories level_two ON level_two.id=item.category_level_two_id
SET item.category_level_two_id=NULL
WHERE level_one.category_code=level_two.category_code
  AND level_one.category_code IN ('A001','A003','A008')
  AND level_two.category_level=2;

-- 分類組合是衍生資料，依修正後的商品重新建立，允許中分類為 NULL。
DROP TABLE IF EXISTS catalog_category_paths;

CREATE TABLE catalog_category_paths (
    id BIGINT NOT NULL AUTO_INCREMENT,
    level_one_id BIGINT NOT NULL,
    level_two_id BIGINT NULL,
    level_two_key BIGINT GENERATED ALWAYS AS (COALESCE(level_two_id,0)) STORED,
    level_three_id BIGINT NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY(id),
    UNIQUE KEY uk_catalog_category_paths
        (level_one_id,level_two_key,level_three_id),
    KEY idx_category_paths_two(level_two_id),
    KEY idx_category_paths_three(level_three_id),
    CONSTRAINT fk_category_paths_one FOREIGN KEY(level_one_id)
        REFERENCES product_categories(id),
    CONSTRAINT fk_category_paths_two FOREIGN KEY(level_two_id)
        REFERENCES product_categories(id),
    CONSTRAINT fk_category_paths_three FOREIGN KEY(level_three_id)
        REFERENCES product_categories(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

INSERT INTO catalog_category_paths(level_one_id,level_two_id,level_three_id)
SELECT DISTINCT
    item.category_level_one_id,
    item.category_level_two_id,
    item.category_level_three_id
FROM catalog_items item
JOIN product_categories level_one
  ON level_one.id=item.category_level_one_id AND level_one.active=TRUE
LEFT JOIN product_categories level_two
  ON level_two.id=item.category_level_two_id
JOIN product_categories level_three
  ON level_three.id=item.category_level_three_id AND level_three.active=TRUE
WHERE item.category_level_one_id IS NOT NULL
  AND item.category_level_three_id IS NOT NULL
  AND (item.category_level_two_id IS NULL OR level_two.active=TRUE)
ON DUPLICATE KEY UPDATE active=TRUE;
