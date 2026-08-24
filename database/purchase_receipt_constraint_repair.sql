-- Database.NET 接續修復版。
-- 請「一次只選取一個 ALTER TABLE 區塊」執行，不要整份一起執行。

-- 第 1 段：重新加入歷程動作限制。
ALTER TABLE purchase_request_history
ADD CONSTRAINT ck_purchase_request_history_action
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
));

-- 第 2 段：刪除舊的原狀態限制。
ALTER TABLE purchase_request_history
DROP CHECK ck_purchase_request_history_from_status;

-- 第 3 段：刪除舊的目標狀態限制。
ALTER TABLE purchase_request_history
DROP CHECK ck_purchase_request_history_to_status;

-- 第 4 段：加入包含 RECEIVING 的原狀態限制。
ALTER TABLE purchase_request_history
ADD CONSTRAINT ck_purchase_request_history_from_status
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
);

-- 第 5 段：加入包含 RECEIVING 的目標狀態限制。
ALTER TABLE purchase_request_history
ADD CONSTRAINT ck_purchase_request_history_to_status
CHECK (to_status IN (
    'DRAFT',
    'SUBMITTED',
    'APPROVED',
    'REJECTED',
    'PURCHASING',
    'RECEIVING',
    'COMPLETED',
    'CANCELLED'
));
