-- 將請購流程加入「驗收入庫中」。只需執行一次。
ALTER TABLE purchase_requests DROP CHECK ck_purchase_requests_status;

ALTER TABLE purchase_requests
    ADD CONSTRAINT ck_purchase_requests_status CHECK(status IN(
        'DRAFT','SUBMITTED','APPROVED','REJECTED','PURCHASING','RECEIVING','COMPLETED','CANCELLED'
    ));

-- 驗收流程也新增了兩種操作歷程，必須一併放入允許清單。
ALTER TABLE purchase_request_history DROP CHECK ck_purchase_request_history_action;

ALTER TABLE purchase_request_history
    ADD CONSTRAINT ck_purchase_request_history_action CHECK(action_code IN(
        'CREATE_DRAFT','UPDATE_DRAFT','SUBMIT','APPROVE','REJECT','RESUBMIT',
        'START_PURCHASING','SEND_RECEIVING','RECEIVE','COMPLETE','CANCEL'
    ));

ALTER TABLE purchase_request_history
    DROP CHECK ck_purchase_request_history_from_status,
    DROP CHECK ck_purchase_request_history_to_status;

ALTER TABLE purchase_request_history
    ADD CONSTRAINT ck_purchase_request_history_from_status CHECK(
        from_status IS NULL OR from_status IN(
            'DRAFT','SUBMITTED','APPROVED','REJECTED','PURCHASING','RECEIVING','COMPLETED','CANCELLED'
        )
    ),
    ADD CONSTRAINT ck_purchase_request_history_to_status CHECK(
        to_status IN(
            'DRAFT','SUBMITTED','APPROVED','REJECTED','PURCHASING','RECEIVING','COMPLETED','CANCELLED'
        )
    );
