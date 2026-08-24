ALTER TABLE material_request_items
    ADD COLUMN available_quantity_snapshot DECIMAL(15,3) NOT NULL DEFAULT 0
    AFTER requested_quantity;
