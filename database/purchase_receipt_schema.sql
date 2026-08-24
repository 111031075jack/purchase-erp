-- 驗收入庫模組。請先執行 inventory_schema.sql 與 purchase_receipt_status_migration.sql。
CREATE TABLE IF NOT EXISTS purchase_receipts (
    id BIGINT NOT NULL AUTO_INCREMENT,
    purchase_request_id BIGINT NOT NULL,
    receipt_no VARCHAR(30) NULL,
    delivery_note_no VARCHAR(80) NOT NULL,
    receipt_date DATE NOT NULL,
    inspection_note VARCHAR(1000) NULL,
    received_by_user_id BIGINT NOT NULL,
    received_by_username VARCHAR(50) NOT NULL,
    received_by_display_name VARCHAR(100) NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_purchase_receipt_request (purchase_request_id),
    UNIQUE KEY uk_purchase_receipt_no (receipt_no),
    CONSTRAINT fk_receipt_request FOREIGN KEY (purchase_request_id) REFERENCES purchase_requests(id),
    CONSTRAINT fk_receipt_user FOREIGN KEY (received_by_user_id) REFERENCES users(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS purchase_receipt_items (
    id BIGINT NOT NULL AUTO_INCREMENT,
    purchase_receipt_id BIGINT NOT NULL,
    purchase_request_item_id BIGINT NOT NULL,
    line_no INT NOT NULL,
    catalog_item_id BIGINT NOT NULL,
    item_code VARCHAR(50) NOT NULL,
    item_name VARCHAR(200) NOT NULL,
    ordered_quantity DECIMAL(15,3) NOT NULL,
    received_quantity DECIMAL(15,3) NOT NULL,
    accepted_quantity DECIMAL(15,3) NOT NULL,
    rejected_quantity DECIMAL(15,3) NOT NULL,
    resolution_status VARCHAR(30) NOT NULL DEFAULT 'NONE',
    item_note VARCHAR(500) NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_receipt_item_line (purchase_receipt_id,line_no),
    CONSTRAINT fk_receipt_item_header FOREIGN KEY (purchase_receipt_id) REFERENCES purchase_receipts(id),
    CONSTRAINT fk_receipt_item_request_item FOREIGN KEY (purchase_request_item_id) REFERENCES purchase_request_items(id),
    CONSTRAINT fk_receipt_item_catalog FOREIGN KEY (catalog_item_id) REFERENCES catalog_items(id),
    CONSTRAINT ck_receipt_quantities CHECK (
        received_quantity >= 0 AND accepted_quantity >= 0 AND rejected_quantity >= 0
        AND received_quantity = accepted_quantity + rejected_quantity
    )
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
