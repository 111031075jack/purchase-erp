-- 驗收異常結案欄位。請一次只執行一個 ALTER 區塊。
ALTER TABLE purchase_request_items
ADD COLUMN exception_closed_quantity DECIMAL(15,3) NOT NULL DEFAULT 0 AFTER quantity,
ADD COLUMN exception_close_reason VARCHAR(1000) NULL AFTER exception_closed_quantity,
ADD COLUMN exception_closed_by_user_id BIGINT NULL AFTER exception_close_reason,
ADD COLUMN exception_closed_by_display_name VARCHAR(100) NULL AFTER exception_closed_by_user_id,
ADD COLUMN exception_closed_at DATETIME NULL AFTER exception_closed_by_display_name;

ALTER TABLE purchase_request_items
ADD CONSTRAINT fk_purchase_item_exception_closer
FOREIGN KEY (exception_closed_by_user_id) REFERENCES users(id)
ON UPDATE RESTRICT ON DELETE RESTRICT;

ALTER TABLE purchase_request_items
ADD CONSTRAINT ck_purchase_item_exception_closed_quantity
CHECK (exception_closed_quantity >= 0 AND exception_closed_quantity <= quantity);
