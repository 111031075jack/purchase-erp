-- 分批驗收與異常追蹤。請一次只執行一個 ALTER/UPDATE 區塊。
-- 必須先建立一般索引接手支援外鍵，才能刪除原本的唯一索引。
ALTER TABLE purchase_receipts
ADD KEY idx_purchase_receipt_request (purchase_request_id);

ALTER TABLE purchase_receipts
DROP INDEX uk_purchase_receipt_request;

ALTER TABLE purchase_receipt_items
ADD COLUMN resolution_status VARCHAR(30) NOT NULL DEFAULT 'NONE' AFTER rejected_quantity;

UPDATE purchase_receipt_items
SET resolution_status = CASE WHEN rejected_quantity > 0 THEN 'PENDING_REPLACEMENT' ELSE 'NONE' END;
