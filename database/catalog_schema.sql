-- ============================================================
-- 供應商主檔、品項主檔與請購明細關聯
-- 適用：MySQL 8+
-- 注意：本檔案中的 ALTER TABLE 請只執行一次
-- ============================================================

CREATE TABLE IF NOT EXISTS suppliers (
    id BIGINT NOT NULL AUTO_INCREMENT,
    supplier_code VARCHAR(30) NOT NULL,
    supplier_name VARCHAR(200) NOT NULL,
    tax_id VARCHAR(20) NULL,

    contact_person VARCHAR(100) NULL,
    phone VARCHAR(50) NULL,
    email VARCHAR(200) NULL,
    address VARCHAR(500) NULL,
    remark VARCHAR(1000) NULL,

    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP,

    PRIMARY KEY (id),
    UNIQUE KEY uk_suppliers_code (supplier_code),
    UNIQUE KEY uk_suppliers_tax_id (tax_id),
    KEY idx_suppliers_name (supplier_name),
    KEY idx_suppliers_active (active)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci;


CREATE TABLE IF NOT EXISTS catalog_items (
    id BIGINT NOT NULL AUTO_INCREMENT,
    item_code VARCHAR(50) NOT NULL,
    item_name VARCHAR(200) NOT NULL,
    category VARCHAR(100) NULL,
    specification VARCHAR(500) NULL,
    unit VARCHAR(30) NOT NULL,

    reference_unit_price DECIMAL(15, 2) NOT NULL DEFAULT 0.00,
    currency_code CHAR(3) NOT NULL DEFAULT 'TWD',
    default_supplier_id BIGINT NULL,

    remark VARCHAR(1000) NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP,

    PRIMARY KEY (id),
    UNIQUE KEY uk_catalog_items_code (item_code),
    KEY idx_catalog_items_name (item_name),
    KEY idx_catalog_items_category (category),
    KEY idx_catalog_items_supplier (default_supplier_id),
    KEY idx_catalog_items_active (active),

    CONSTRAINT fk_catalog_items_default_supplier
        FOREIGN KEY (default_supplier_id)
        REFERENCES suppliers (id)
        ON UPDATE RESTRICT
        ON DELETE RESTRICT,

    CONSTRAINT ck_catalog_items_reference_price
        CHECK (reference_unit_price >= 0),

    CONSTRAINT ck_catalog_items_currency
        CHECK (currency_code REGEXP '^[A-Z]{3}$')
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci;


-- 舊的手動測試明細沒有品項主檔來源，因此兩欄允許 NULL。
ALTER TABLE purchase_request_items
    ADD COLUMN catalog_item_id BIGINT NULL
        AFTER line_no,
    ADD COLUMN item_code VARCHAR(50) NULL
        AFTER catalog_item_id;

ALTER TABLE purchase_request_items
    ADD KEY idx_purchase_request_items_catalog_item (
        catalog_item_id
    ),
    ADD CONSTRAINT fk_purchase_request_items_catalog_item
        FOREIGN KEY (catalog_item_id)
        REFERENCES catalog_items (id)
        ON UPDATE RESTRICT
        ON DELETE RESTRICT;


-- 第一批測試供應商。使用相同代碼時會更新名稱，不會重複新增。
INSERT INTO suppliers (
    supplier_code,
    supplier_name,
    contact_person,
    phone,
    email
)
VALUES
    ('SUP-IT-001', '宏達資訊設備有限公司', '王業務', '02-2345-6789', 'sales@hongda.example'),
    ('SUP-OFFICE-001', '大華辦公用品有限公司', '陳小姐', '02-2233-4455', 'service@dahua.example'),
    ('SUP-FACILITY-001', '永安設備有限公司', '林先生', '03-555-7788', 'contact@yongan.example')
ON DUPLICATE KEY UPDATE
    supplier_name = VALUES(supplier_name),
    contact_person = VALUES(contact_person),
    phone = VALUES(phone),
    email = VALUES(email);


-- 第一批測試品項，方便立即測試搜尋與自動帶入。
INSERT INTO catalog_items (
    item_code,
    item_name,
    category,
    specification,
    unit,
    reference_unit_price,
    currency_code,
    default_supplier_id
)
SELECT
    source.item_code,
    source.item_name,
    source.category,
    source.specification,
    source.unit,
    source.reference_unit_price,
    source.currency_code,
    supplier.id
FROM (
    SELECT
        'IT-NB-001' AS item_code,
        '商務筆記型電腦' AS item_name,
        '資訊設備' AS category,
        '14 吋、16GB RAM、512GB SSD' AS specification,
        '台' AS unit,
        35000.00 AS reference_unit_price,
        'TWD' AS currency_code,
        'SUP-IT-001' AS supplier_code

    UNION ALL

    SELECT
        'IT-MOUSE-001',
        '無線滑鼠',
        '資訊設備',
        '2.4GHz 無線連線',
        '個',
        800.00,
        'TWD',
        'SUP-IT-001'

    UNION ALL

    SELECT
        'OFF-PAPER-A4',
        'A4 影印紙',
        '辦公用品',
        '80gsm，500 張／包',
        '箱',
        1250.00,
        'TWD',
        'SUP-OFFICE-001'

    UNION ALL

    SELECT
        'OFF-PEN-BLUE',
        '藍色原子筆',
        '辦公用品',
        '0.5mm',
        '盒',
        180.00,
        'TWD',
        'SUP-OFFICE-001'
) AS source
JOIN suppliers supplier
    ON supplier.supplier_code = source.supplier_code
ON DUPLICATE KEY UPDATE
    item_name = VALUES(item_name),
    category = VALUES(category),
    specification = VALUES(specification),
    unit = VALUES(unit),
    reference_unit_price = VALUES(reference_unit_price),
    currency_code = VALUES(currency_code),
    default_supplier_id = VALUES(default_supplier_id);
