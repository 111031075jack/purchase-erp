-- ============================================================
-- 請購管理：第一版資料庫結構
-- 適用：MySQL 8+
-- ============================================================

CREATE TABLE IF NOT EXISTS purchase_requests (
    id BIGINT NOT NULL AUTO_INCREMENT,

    -- 由 Java 在新增主檔取得 id 後產生，例如 PR-202608-000001
    request_no VARCHAR(30) NULL,

    requester_id BIGINT NOT NULL,
    requester_username VARCHAR(50) NOT NULL,
    requester_display_name VARCHAR(100) NOT NULL,

    department_id BIGINT NOT NULL,
    department_code VARCHAR(20) NOT NULL,
    department_name VARCHAR(100) NOT NULL,

    request_date DATE NOT NULL,
    needed_by_date DATE NULL,
    purpose VARCHAR(500) NOT NULL,
    remark VARCHAR(1000) NULL,

    currency_code CHAR(3) NOT NULL DEFAULT 'TWD',
    estimated_total DECIMAL(15, 2) NOT NULL DEFAULT 0.00,

    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    version_no INT NOT NULL DEFAULT 0,

    submitted_at DATETIME NULL,
    approved_at DATETIME NULL,
    completed_at DATETIME NULL,
    cancelled_at DATETIME NULL,

    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP,

    PRIMARY KEY (id),
    UNIQUE KEY uk_purchase_requests_request_no (request_no),
    KEY idx_purchase_requests_requester (requester_id),
    KEY idx_purchase_requests_department (department_id),
    KEY idx_purchase_requests_status (status),
    KEY idx_purchase_requests_request_date (request_date),

    CONSTRAINT fk_purchase_requests_requester
        FOREIGN KEY (requester_id)
        REFERENCES users (id)
        ON UPDATE RESTRICT
        ON DELETE RESTRICT,

    CONSTRAINT fk_purchase_requests_department
        FOREIGN KEY (department_id)
        REFERENCES departments (id)
        ON UPDATE RESTRICT
        ON DELETE RESTRICT,

    CONSTRAINT ck_purchase_requests_status
        CHECK (status IN (
            'DRAFT',
            'SUBMITTED',
            'APPROVED',
            'REJECTED',
            'PURCHASING',
            'RECEIVING',
            'COMPLETED',
            'CANCELLED'
        )),

    CONSTRAINT ck_purchase_requests_total
        CHECK (estimated_total >= 0),

    CONSTRAINT ck_purchase_requests_version
        CHECK (version_no >= 0)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci;


CREATE TABLE IF NOT EXISTS purchase_request_items (
    id BIGINT NOT NULL AUTO_INCREMENT,
    purchase_request_id BIGINT NOT NULL,
    line_no INT NOT NULL,

    item_name VARCHAR(200) NOT NULL,
    specification VARCHAR(500) NULL,
    quantity DECIMAL(15, 3) NOT NULL,
    unit VARCHAR(30) NOT NULL,
    estimated_unit_price DECIMAL(15, 2) NOT NULL,

    estimated_amount DECIMAL(15, 2)
        GENERATED ALWAYS AS (
            ROUND(quantity * estimated_unit_price, 2)
        ) STORED,

    suggested_supplier VARCHAR(200) NULL,
    remark VARCHAR(500) NULL,

    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP,

    PRIMARY KEY (id),
    UNIQUE KEY uk_purchase_request_items_line (
        purchase_request_id,
        line_no
    ),
    KEY idx_purchase_request_items_request (
        purchase_request_id
    ),

    CONSTRAINT fk_purchase_request_items_request
        FOREIGN KEY (purchase_request_id)
        REFERENCES purchase_requests (id)
        ON UPDATE RESTRICT
        ON DELETE RESTRICT,

    CONSTRAINT ck_purchase_request_items_line
        CHECK (line_no > 0),

    CONSTRAINT ck_purchase_request_items_quantity
        CHECK (quantity > 0),

    CONSTRAINT ck_purchase_request_items_unit_price
        CHECK (estimated_unit_price >= 0)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci;


CREATE TABLE IF NOT EXISTS purchase_request_history (
    id BIGINT NOT NULL AUTO_INCREMENT,
    purchase_request_id BIGINT NOT NULL,

    action_by_user_id BIGINT NOT NULL,
    action_by_username VARCHAR(50) NOT NULL,
    action_by_display_name VARCHAR(100) NOT NULL,

    action_code VARCHAR(30) NOT NULL,
    from_status VARCHAR(20) NULL,
    to_status VARCHAR(20) NOT NULL,
    comment VARCHAR(1000) NULL,
    action_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,

    PRIMARY KEY (id),
    KEY idx_purchase_request_history_request (
        purchase_request_id,
        action_at
    ),
    KEY idx_purchase_request_history_actor (
        action_by_user_id
    ),

    CONSTRAINT fk_purchase_request_history_request
        FOREIGN KEY (purchase_request_id)
        REFERENCES purchase_requests (id)
        ON UPDATE RESTRICT
        ON DELETE RESTRICT,

    CONSTRAINT fk_purchase_request_history_actor
        FOREIGN KEY (action_by_user_id)
        REFERENCES users (id)
        ON UPDATE RESTRICT
        ON DELETE RESTRICT,

    CONSTRAINT ck_purchase_request_history_action
        CHECK (action_code IN (
            'CREATE_DRAFT',
            'UPDATE_DRAFT',
            'SUBMIT',
            'APPROVE',
            'REJECT',
            'RESUBMIT',
            'START_PURCHASING',
            'SEND_RECEIVING',
            'RECEIVE',
            'COMPLETE',
            'CANCEL'
        )),

    CONSTRAINT ck_purchase_request_history_from_status
        CHECK (
            from_status IS NULL
            OR from_status IN (
                'DRAFT',
                'SUBMITTED',
                'APPROVED',
                'REJECTED',
                'PURCHASING',
                'RECEIVING',
                'COMPLETED',
                'CANCELLED'
            )
        ),

    CONSTRAINT ck_purchase_request_history_to_status
        CHECK (to_status IN (
            'DRAFT',
            'SUBMITTED',
            'APPROVED',
            'REJECTED',
            'PURCHASING',
            'RECEIVING',
            'COMPLETED',
            'CANCELLED'
        ))
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci;
