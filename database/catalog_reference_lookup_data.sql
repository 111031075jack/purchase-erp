-- 正式 MES 對照資料。可重複執行，不會刪除商品。
-- 請先執行 catalog_reference_schema.sql，再執行本檔。

CREATE TABLE IF NOT EXISTS product_types (
    id BIGINT NOT NULL AUTO_INCREMENT,
    type_code VARCHAR(20) NOT NULL,
    type_name VARCHAR(100) NOT NULL,
    lot_tracking_required BOOLEAN NOT NULL DEFAULT FALSE,
    expiry_tracking_required BOOLEAN NOT NULL DEFAULT FALSE,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_product_types_code (type_code),
    UNIQUE KEY uk_product_types_name (type_name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

SET @add_product_type_column = IF(
    (SELECT COUNT(*) FROM information_schema.columns
     WHERE table_schema = DATABASE() AND table_name = 'catalog_items'
       AND column_name = 'product_type_id') = 0,
    'ALTER TABLE catalog_items ADD COLUMN product_type_id BIGINT NULL AFTER category',
    'SELECT 1'
);
PREPARE statement_to_run FROM @add_product_type_column;
EXECUTE statement_to_run;
DEALLOCATE PREPARE statement_to_run;

SET @add_product_type_fk = IF(
    (SELECT COUNT(*) FROM information_schema.table_constraints
     WHERE constraint_schema = DATABASE() AND table_name = 'catalog_items'
       AND constraint_name = 'fk_catalog_items_product_type') = 0,
    'ALTER TABLE catalog_items ADD KEY idx_catalog_items_product_type (product_type_id), ADD CONSTRAINT fk_catalog_items_product_type FOREIGN KEY (product_type_id) REFERENCES product_types(id)',
    'SELECT 1'
);
PREPARE statement_to_run FROM @add_product_type_fk;
EXECUTE statement_to_run;
DEALLOCATE PREPARE statement_to_run;

INSERT INTO product_types
    (type_code, type_name, lot_tracking_required, expiry_tracking_required)
VALUES
    ('01','生產原料',FALSE,FALSE), ('02','生產包材',FALSE,FALSE),
    ('03','外購商品',TRUE,FALSE),  ('04','包材',FALSE,FALSE),
    ('05','耗材',FALSE,FALSE),    ('06','其他',FALSE,FALSE),
    ('07','清潔用品',FALSE,FALSE)
ON DUPLICATE KEY UPDATE
    type_name=VALUES(type_name),
    lot_tracking_required=VALUES(lot_tracking_required),
    expiry_tracking_required=VALUES(expiry_tracking_required);

INSERT INTO measurement_units (unit_code, unit_name) VALUES
 ('U001','KG'),('U002','ML'),('U003','包'),('U004','箱'),
 ('U005','盒'),('U006','個'),('U007','式'),('U008','件'),
 ('U009','公斤'),('U010','g'),('U011','捲'),('U012','組'),
 ('U013','袋'),('U014','臺斤'),('U015','梯'),('U016','打')
ON DUPLICATE KEY UPDATE unit_name=VALUES(unit_name), active=TRUE;

UPDATE product_categories SET category_name = CASE category_code
 WHEN 'A001' THEN '巧克力' WHEN 'A002' THEN '生產包材'
 WHEN 'A003' THEN '清潔用品' WHEN 'A004' THEN '生產原料'
 WHEN 'A005' THEN '耗材' WHEN 'A006' THEN '食品原料'
 WHEN 'A007' THEN '設備用品' WHEN 'A008' THEN '其他'
 ELSE category_name END
WHERE category_level=1;

UPDATE product_categories SET category_name = CASE category_code
 WHEN 'A101' THEN '停用' WHEN 'B001' THEN '可可粉'
 WHEN 'B002' THEN '白巧克力' WHEN 'B003' THEN '黑巧克力'
 WHEN 'B004' THEN '液態' WHEN 'B005' THEN '固態'
 WHEN 'B006' THEN '海綿類' WHEN 'B007' THEN '高脂'
 WHEN 'B008' THEN '中脂' WHEN 'B009' THEN '衣物'
 WHEN 'B010' THEN '手套類' WHEN 'B011' THEN '清潔用品'
 WHEN 'B012' THEN '堅果類' WHEN 'B013' THEN '茶類'
 WHEN 'B014' THEN '包材類' WHEN 'B015' THEN '設備類'
 WHEN 'B016' THEN '其他' ELSE category_name END
WHERE category_level=2;

UPDATE product_categories SET category_name = CASE category_code
 WHEN 'C001' THEN '國產' WHEN 'C002' THEN '進口'
 ELSE category_name END
WHERE category_level=3;

UPDATE catalog_items item
JOIN product_types type_value ON type_value.type_name = item.category
SET item.product_type_id = type_value.id;
