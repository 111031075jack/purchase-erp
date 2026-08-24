CREATE TABLE IF NOT EXISTS material_requests (
 id BIGINT NOT NULL AUTO_INCREMENT, request_no VARCHAR(30) NULL,
 requester_id BIGINT NOT NULL, requester_username VARCHAR(50) NOT NULL, requester_display_name VARCHAR(100) NOT NULL,
 department_id BIGINT NOT NULL, department_code VARCHAR(30) NOT NULL, department_name VARCHAR(100) NOT NULL,
 warehouse_id BIGINT NOT NULL, warehouse_code VARCHAR(30) NOT NULL, warehouse_name VARCHAR(100) NOT NULL,
 purpose VARCHAR(500) NOT NULL, remark VARCHAR(1000) NULL,
 status VARCHAR(20) NOT NULL DEFAULT 'DRAFT', submitted_at DATETIME NULL, completed_at DATETIME NULL,
 created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP, updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
 PRIMARY KEY(id), UNIQUE KEY uk_material_request_no(request_no), KEY idx_material_request_status(status),
 CONSTRAINT fk_material_request_user FOREIGN KEY(requester_id) REFERENCES users(id) ON UPDATE RESTRICT ON DELETE RESTRICT,
 CONSTRAINT fk_material_request_warehouse FOREIGN KEY(warehouse_id) REFERENCES warehouses(id) ON UPDATE RESTRICT ON DELETE RESTRICT,
 CONSTRAINT ck_material_request_status CHECK(status IN('DRAFT','SUBMITTED','REJECTED','ISSUING','COMPLETED','CANCELLED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS material_request_items (
 id BIGINT NOT NULL AUTO_INCREMENT, material_request_id BIGINT NOT NULL, line_no INT NOT NULL,
 catalog_item_id BIGINT NOT NULL, item_code VARCHAR(50) NOT NULL, item_name VARCHAR(200) NOT NULL,
 specification VARCHAR(500) NULL, unit VARCHAR(30) NOT NULL,
 requested_quantity DECIMAL(15,3) NOT NULL, available_quantity_snapshot DECIMAL(15,3) NOT NULL DEFAULT 0,
 issued_quantity DECIMAL(15,3) NOT NULL DEFAULT 0,
 remark VARCHAR(500) NULL, PRIMARY KEY(id), UNIQUE KEY uk_material_request_line(material_request_id,line_no),
 CONSTRAINT fk_material_item_request FOREIGN KEY(material_request_id) REFERENCES material_requests(id) ON UPDATE RESTRICT ON DELETE RESTRICT,
 CONSTRAINT fk_material_item_catalog FOREIGN KEY(catalog_item_id) REFERENCES catalog_items(id) ON UPDATE RESTRICT ON DELETE RESTRICT,
 CONSTRAINT ck_material_requested_qty CHECK(requested_quantity>0), CONSTRAINT ck_material_issued_qty CHECK(issued_quantity>=0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS material_request_history (
 id BIGINT NOT NULL AUTO_INCREMENT, material_request_id BIGINT NOT NULL,
 action_by_user_id BIGINT NOT NULL, action_by_display_name VARCHAR(100) NOT NULL,
 action_code VARCHAR(30) NOT NULL, from_status VARCHAR(20) NULL, to_status VARCHAR(20) NOT NULL,
 comment VARCHAR(1000) NULL, action_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 PRIMARY KEY(id), KEY idx_material_history(material_request_id,action_at),
 CONSTRAINT fk_material_history_request FOREIGN KEY(material_request_id) REFERENCES material_requests(id) ON UPDATE RESTRICT ON DELETE RESTRICT,
 CONSTRAINT fk_material_history_user FOREIGN KEY(action_by_user_id) REFERENCES users(id) ON UPDATE RESTRICT ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
