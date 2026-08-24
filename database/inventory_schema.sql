-- 獨立庫存模組底層：倉庫、即時結存、異動流水帳。
CREATE TABLE IF NOT EXISTS warehouses (
    id BIGINT NOT NULL AUTO_INCREMENT,
    warehouse_code VARCHAR(30) NOT NULL,
    warehouse_name VARCHAR(100) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_warehouses_code (warehouse_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

INSERT INTO warehouses (warehouse_code, warehouse_name, active)
VALUES ('MAIN', '主要倉庫', TRUE)
ON DUPLICATE KEY UPDATE warehouse_name=VALUES(warehouse_name);

CREATE TABLE IF NOT EXISTS inventory_balances (
    id BIGINT NOT NULL AUTO_INCREMENT,
    warehouse_id BIGINT NOT NULL,
    catalog_item_id BIGINT NOT NULL,
    quantity_on_hand DECIMAL(15,3) NOT NULL DEFAULT 0,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_inventory_balance (warehouse_id, catalog_item_id),
    KEY idx_inventory_balance_item (catalog_item_id),
    CONSTRAINT fk_inventory_balance_warehouse FOREIGN KEY (warehouse_id)
        REFERENCES warehouses(id) ON UPDATE RESTRICT ON DELETE RESTRICT,
    CONSTRAINT fk_inventory_balance_item FOREIGN KEY (catalog_item_id)
        REFERENCES catalog_items(id) ON UPDATE RESTRICT ON DELETE RESTRICT,
    CONSTRAINT ck_inventory_balance_nonnegative CHECK (quantity_on_hand >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS inventory_transactions (
    id BIGINT NOT NULL AUTO_INCREMENT,
    warehouse_id BIGINT NOT NULL,
    catalog_item_id BIGINT NOT NULL,
    transaction_type VARCHAR(30) NOT NULL,
    quantity_change DECIMAL(15,3) NOT NULL,
    quantity_after DECIMAL(15,3) NOT NULL,
    reference_type VARCHAR(30) NULL,
    reference_no VARCHAR(80) NULL,
    remark VARCHAR(500) NULL,
    operated_by_user_id BIGINT NOT NULL,
    operated_by_username VARCHAR(50) NOT NULL,
    operated_by_display_name VARCHAR(100) NOT NULL,
    transaction_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_inventory_transaction_item (catalog_item_id, transaction_at),
    KEY idx_inventory_transaction_warehouse (warehouse_id, transaction_at),
    CONSTRAINT fk_inventory_transaction_warehouse FOREIGN KEY (warehouse_id)
        REFERENCES warehouses(id) ON UPDATE RESTRICT ON DELETE RESTRICT,
    CONSTRAINT fk_inventory_transaction_item FOREIGN KEY (catalog_item_id)
        REFERENCES catalog_items(id) ON UPDATE RESTRICT ON DELETE RESTRICT,
    CONSTRAINT fk_inventory_transaction_user FOREIGN KEY (operated_by_user_id)
        REFERENCES users(id) ON UPDATE RESTRICT ON DELETE RESTRICT,
    CONSTRAINT ck_inventory_transaction_type CHECK (transaction_type IN (
        'OPENING_BALANCE','PURCHASE_RECEIPT','MATERIAL_ISSUE','RETURN_IN','SUPPLIER_RETURN','STOCK_ADJUSTMENT'
    )),
    CONSTRAINT ck_inventory_transaction_nonzero CHECK (quantity_change <> 0),
    CONSTRAINT ck_inventory_transaction_after CHECK (quantity_after >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
