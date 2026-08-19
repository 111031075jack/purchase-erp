-- ============================================================
-- 商品分類主檔、單位主檔，以及既有 MES 匯入資料移轉
-- MySQL 8+
-- 請整份依序執行一次。重複執行 INSERT 區段不會建立重複資料。
-- ============================================================

CREATE TABLE IF NOT EXISTS product_categories (
    id BIGINT NOT NULL AUTO_INCREMENT,
    category_code VARCHAR(30) NOT NULL,
    category_name VARCHAR(100) NOT NULL,
    category_level TINYINT NOT NULL,
    parent_id BIGINT NULL,
    parent_key BIGINT GENERATED ALWAYS AS (COALESCE(parent_id, 0)) STORED,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_product_categories_path (
        category_level, category_code, parent_key
    ),
    KEY idx_product_categories_parent (parent_id),
    KEY idx_product_categories_active (active),
    CONSTRAINT fk_product_categories_parent
        FOREIGN KEY (parent_id) REFERENCES product_categories (id),
    CONSTRAINT ck_product_categories_level
        CHECK (category_level BETWEEN 1 AND 3),
    CONSTRAINT ck_product_categories_parent
        CHECK ((category_level = 1 AND parent_id IS NULL)
            OR (category_level IN (2, 3) AND parent_id IS NOT NULL))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS measurement_units (
    id BIGINT NOT NULL AUTO_INCREMENT,
    unit_code VARCHAR(30) NOT NULL,
    unit_name VARCHAR(100) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_measurement_units_code (unit_code),
    KEY idx_measurement_units_active (active)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

ALTER TABLE catalog_items
    ADD COLUMN item_full_name VARCHAR(500) NULL AFTER item_name,
    ADD COLUMN item_description VARCHAR(1000) NULL AFTER specification,
    ADD COLUMN storage_condition VARCHAR(50) NULL AFTER item_description,
    ADD COLUMN category_level_one_id BIGINT NULL AFTER category,
    ADD COLUMN category_level_two_id BIGINT NULL AFTER category_level_one_id,
    ADD COLUMN category_level_three_id BIGINT NULL AFTER category_level_two_id,
    ADD COLUMN purchase_unit_id BIGINT NULL AFTER unit,
    ADD COLUMN conversion_unit_id BIGINT NULL AFTER purchase_unit_id;

ALTER TABLE catalog_items
    ADD KEY idx_catalog_items_category_one (category_level_one_id),
    ADD KEY idx_catalog_items_category_two (category_level_two_id),
    ADD KEY idx_catalog_items_category_three (category_level_three_id),
    ADD KEY idx_catalog_items_purchase_unit (purchase_unit_id),
    ADD KEY idx_catalog_items_conversion_unit (conversion_unit_id),
    ADD CONSTRAINT fk_catalog_items_category_one
        FOREIGN KEY (category_level_one_id) REFERENCES product_categories (id),
    ADD CONSTRAINT fk_catalog_items_category_two
        FOREIGN KEY (category_level_two_id) REFERENCES product_categories (id),
    ADD CONSTRAINT fk_catalog_items_category_three
        FOREIGN KEY (category_level_three_id) REFERENCES product_categories (id),
    ADD CONSTRAINT fk_catalog_items_purchase_unit
        FOREIGN KEY (purchase_unit_id) REFERENCES measurement_units (id),
    ADD CONSTRAINT fk_catalog_items_conversion_unit
        FOREIGN KEY (conversion_unit_id) REFERENCES measurement_units (id);

-- 從已匯入商品建立單位代碼。Excel 沒有中文名稱，因此先標記為「待補名稱」。
INSERT INTO measurement_units (unit_code, unit_name)
SELECT DISTINCT TRIM(unit), CONCAT('待補名稱（', TRIM(unit), '）')
FROM catalog_items
WHERE TRIM(COALESCE(unit, '')) <> ''
ON DUPLICATE KEY UPDATE unit_code = VALUES(unit_code);

INSERT INTO measurement_units (unit_code, unit_name)
SELECT DISTINCT
    TRIM(SUBSTRING_INDEX(SUBSTRING_INDEX(remark, '轉換單位：', -1), '；', 1)),
    CONCAT('待補名稱（',
        TRIM(SUBSTRING_INDEX(SUBSTRING_INDEX(remark, '轉換單位：', -1), '；', 1)), '）')
FROM catalog_items
WHERE remark LIKE '%轉換單位：%'
ON DUPLICATE KEY UPDATE unit_code = VALUES(unit_code);

-- 依照備註中的「A / B / C」路徑建立三級分類。
INSERT INTO product_categories (
    category_code, category_name, category_level, parent_id
)
SELECT DISTINCT
    TRIM(SUBSTRING_INDEX(
        SUBSTRING_INDEX(SUBSTRING_INDEX(remark, '分類代碼：', -1), '；', 1),
        ' / ', 1)),
    CONCAT('待補名稱（',
        TRIM(SUBSTRING_INDEX(
            SUBSTRING_INDEX(SUBSTRING_INDEX(remark, '分類代碼：', -1), '；', 1),
            ' / ', 1)), '）'),
    1,
    NULL
FROM catalog_items
WHERE remark LIKE '%分類代碼：% / % / %'
ON DUPLICATE KEY UPDATE category_code = VALUES(category_code);

INSERT INTO product_categories (
    category_code, category_name, category_level, parent_id
)
SELECT DISTINCT
    TRIM(SUBSTRING_INDEX(SUBSTRING_INDEX(
        SUBSTRING_INDEX(SUBSTRING_INDEX(item.remark, '分類代碼：', -1), '；', 1),
        ' / ', 2), ' / ', -1)),
    CONCAT('待補名稱（',
        TRIM(SUBSTRING_INDEX(SUBSTRING_INDEX(
            SUBSTRING_INDEX(SUBSTRING_INDEX(item.remark, '分類代碼：', -1), '；', 1),
            ' / ', 2), ' / ', -1)), '）'),
    2,
    parent.id
FROM catalog_items item
JOIN product_categories parent
  ON parent.category_level = 1
 AND parent.category_code = TRIM(SUBSTRING_INDEX(
        SUBSTRING_INDEX(SUBSTRING_INDEX(item.remark, '分類代碼：', -1), '；', 1),
        ' / ', 1))
WHERE item.remark LIKE '%分類代碼：% / % / %'
ON DUPLICATE KEY UPDATE category_code = VALUES(category_code);

INSERT INTO product_categories (
    category_code, category_name, category_level, parent_id
)
SELECT DISTINCT
    TRIM(SUBSTRING_INDEX(
        SUBSTRING_INDEX(SUBSTRING_INDEX(item.remark, '分類代碼：', -1), '；', 1),
        ' / ', -1)),
    CONCAT('待補名稱（',
        TRIM(SUBSTRING_INDEX(
            SUBSTRING_INDEX(SUBSTRING_INDEX(item.remark, '分類代碼：', -1), '；', 1),
            ' / ', -1)), '）'),
    3,
    level_two.id
FROM catalog_items item
JOIN product_categories level_one
  ON level_one.category_level = 1
 AND level_one.category_code = TRIM(SUBSTRING_INDEX(
        SUBSTRING_INDEX(SUBSTRING_INDEX(item.remark, '分類代碼：', -1), '；', 1),
        ' / ', 1))
JOIN product_categories level_two
  ON level_two.category_level = 2
 AND level_two.parent_id = level_one.id
 AND level_two.category_code = TRIM(SUBSTRING_INDEX(SUBSTRING_INDEX(
        SUBSTRING_INDEX(SUBSTRING_INDEX(item.remark, '分類代碼：', -1), '；', 1),
        ' / ', 2), ' / ', -1))
WHERE item.remark LIKE '%分類代碼：% / % / %'
ON DUPLICATE KEY UPDATE category_code = VALUES(category_code);

-- 把既有文字資料連接到新的主檔 ID。
UPDATE catalog_items item
LEFT JOIN measurement_units purchase_unit
  ON purchase_unit.unit_code = item.unit
LEFT JOIN measurement_units conversion_unit
  ON conversion_unit.unit_code = TRIM(SUBSTRING_INDEX(
        SUBSTRING_INDEX(item.remark, '轉換單位：', -1), '；', 1))
LEFT JOIN product_categories level_one
  ON level_one.category_level = 1
 AND level_one.category_code = TRIM(SUBSTRING_INDEX(
        SUBSTRING_INDEX(SUBSTRING_INDEX(item.remark, '分類代碼：', -1), '；', 1),
        ' / ', 1))
LEFT JOIN product_categories level_two
  ON level_two.category_level = 2
 AND level_two.parent_id = level_one.id
 AND level_two.category_code = TRIM(SUBSTRING_INDEX(SUBSTRING_INDEX(
        SUBSTRING_INDEX(SUBSTRING_INDEX(item.remark, '分類代碼：', -1), '；', 1),
        ' / ', 2), ' / ', -1))
LEFT JOIN product_categories level_three
  ON level_three.category_level = 3
 AND level_three.parent_id = level_two.id
 AND level_three.category_code = TRIM(SUBSTRING_INDEX(
        SUBSTRING_INDEX(SUBSTRING_INDEX(item.remark, '分類代碼：', -1), '；', 1),
        ' / ', -1))
SET item.purchase_unit_id = purchase_unit.id,
    item.conversion_unit_id = conversion_unit.id,
    item.category_level_one_id = level_one.id,
    item.category_level_two_id = level_two.id,
    item.category_level_three_id = level_three.id,
    item.item_full_name = CASE WHEN item.remark LIKE '%品項全名：%'
        THEN NULLIF(TRIM(SUBSTRING_INDEX(
            SUBSTRING_INDEX(item.remark, '品項全名：', -1), '；', 1)), '') END,
    item.item_description = CASE WHEN item.remark LIKE '%品項說明：%'
        THEN NULLIF(TRIM(SUBSTRING_INDEX(
            SUBSTRING_INDEX(item.remark, '品項說明：', -1), '；', 1)), '') END,
    item.storage_condition = CASE WHEN item.remark LIKE '%保存溫層：%'
        THEN NULLIF(TRIM(SUBSTRING_INDEX(
            SUBSTRING_INDEX(item.remark, '保存溫層：', -1), '；', 1)), '') END;
