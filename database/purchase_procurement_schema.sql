-- 請購單採購處理資料。一張請購單目前對應一筆採購追蹤資料。
CREATE TABLE IF NOT EXISTS purchase_request_procurements (
    id BIGINT NOT NULL AUTO_INCREMENT,
    purchase_request_id BIGINT NOT NULL,
    purchase_order_no VARCHAR(50) NOT NULL,
    supplier_name VARCHAR(200) NOT NULL,
    warehouse_id BIGINT NOT NULL,
    warehouse_code VARCHAR(30) NOT NULL,
    warehouse_name VARCHAR(100) NOT NULL,
    expected_delivery_date DATE NULL,
    procurement_note VARCHAR(1000) NULL,
    handled_by_user_id BIGINT NOT NULL,
    handled_by_username VARCHAR(50) NOT NULL,
    handled_by_display_name VARCHAR(100) NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_procurement_request (purchase_request_id),
    KEY idx_procurement_order_no (purchase_order_no),
    CONSTRAINT fk_procurement_request FOREIGN KEY (purchase_request_id)
        REFERENCES purchase_requests(id) ON UPDATE RESTRICT ON DELETE RESTRICT,
    CONSTRAINT fk_procurement_handler FOREIGN KEY (handled_by_user_id)
        REFERENCES users(id) ON UPDATE RESTRICT ON DELETE RESTRICT,
    CONSTRAINT fk_procurement_warehouse FOREIGN KEY (warehouse_id)
        REFERENCES warehouses(id) ON UPDATE RESTRICT ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
