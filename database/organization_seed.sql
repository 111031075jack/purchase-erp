USE purchase_erp;

-- 部門是組織單位，不等同於職稱或系統權限。
INSERT INTO departments (code, name, active)
VALUES
    ('ADM',   '行政部',       TRUE),
    ('HR',    '人力資源部',   TRUE),
    ('FIN',   '財務部',       TRUE),
    ('ACC',   '會計部',       TRUE),
    ('PUR',   '採購部',       TRUE),
    ('SALES', '業務部',       TRUE),
    ('MKT',   '行銷部',       TRUE),
    ('RD',    '研發部',       TRUE),
    ('IT',    '資訊部',       TRUE),
    ('QA',    '品質管理部',   TRUE),
    ('PROD',  '生產製造部',   TRUE),
    ('WH',    '倉儲部',       TRUE),
    ('LOG',   '物流部',       TRUE),
    ('CS',    '客服部',       TRUE),
    ('LEGAL', '法務部',       TRUE)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    active = VALUES(active);

-- 職稱是人員在公司中的職級，不等同於 ADMIN、APPROVER 等系統權限。
CREATE TABLE IF NOT EXISTS positions (
    id BIGINT NOT NULL AUTO_INCREMENT,
    code VARCHAR(30) NOT NULL,
    name VARCHAR(100) NOT NULL,
    level_order INT NOT NULL DEFAULT 0,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL
        DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP,

    PRIMARY KEY (id),
    UNIQUE KEY uk_positions_code (code)
);

INSERT INTO positions (code, name, level_order, active)
VALUES
    ('CHAIRPERSON',    '董事長',     100, TRUE),
    ('GENERAL_MGR',    '總經理',      90, TRUE),
    ('DEPUTY_GM',      '副總經理',    85, TRUE),
    ('ASSOCIATE_VP',   '協理',        80, TRUE),
    ('DIRECTOR',       '處長／總監',  70, TRUE),
    ('MANAGER',        '經理',        60, TRUE),
    ('ASSISTANT_MGR',  '副理',        55, TRUE),
    ('SECTION_CHIEF',  '課長',        50, TRUE),
    ('TEAM_LEADER',    '組長',        45, TRUE),
    ('SR_SPECIALIST',  '資深專員',    35, TRUE),
    ('SPECIALIST',     '專員',        30, TRUE),
    ('ASSISTANT',      '助理',        20, TRUE),
    ('INTERN',         '實習生',      10, TRUE)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    level_order = VALUES(level_order),
    active = VALUES(active);

SELECT id, code, name, active
FROM departments
ORDER BY code;

SELECT id, code, name, level_order, active
FROM positions
ORDER BY level_order DESC, id;
