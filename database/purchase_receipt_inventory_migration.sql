-- 讓採購完成時知道商品要收入哪一個倉庫。
-- 現有採購資料先補為 MAIN；執行前請確認 warehouses 已有 MAIN。
ALTER TABLE purchase_request_procurements
    ADD COLUMN warehouse_id BIGINT NULL AFTER supplier_name,
    ADD COLUMN warehouse_code VARCHAR(30) NULL AFTER warehouse_id,
    ADD COLUMN warehouse_name VARCHAR(100) NULL AFTER warehouse_code;

UPDATE purchase_request_procurements p
JOIN warehouses w ON w.warehouse_code = 'MAIN'
SET p.warehouse_id = w.id,
    p.warehouse_code = w.warehouse_code,
    p.warehouse_name = w.warehouse_name
WHERE p.warehouse_id IS NULL;

ALTER TABLE purchase_request_procurements
    MODIFY warehouse_id BIGINT NOT NULL,
    MODIFY warehouse_code VARCHAR(30) NOT NULL,
    MODIFY warehouse_name VARCHAR(100) NOT NULL,
    ADD KEY idx_procurement_warehouse (warehouse_id),
    ADD CONSTRAINT fk_procurement_warehouse FOREIGN KEY (warehouse_id)
        REFERENCES warehouses(id) ON UPDATE RESTRICT ON DELETE RESTRICT;
