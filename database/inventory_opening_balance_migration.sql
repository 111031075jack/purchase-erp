-- 已經執行過 inventory_schema.sql 的資料庫，請再執行本檔一次。
ALTER TABLE inventory_transactions
    DROP CHECK ck_inventory_transaction_type;

ALTER TABLE inventory_transactions
    ADD CONSTRAINT ck_inventory_transaction_type CHECK (transaction_type IN (
        'OPENING_BALANCE','PURCHASE_RECEIPT','MATERIAL_ISSUE','RETURN_IN',
        'SUPPLIER_RETURN','STOCK_ADJUSTMENT'
    ));
