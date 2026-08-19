package com.company.erp.purchaseerp.model;

public enum PurchaseRequestAction {
    CREATE_DRAFT("建立草稿"),
    UPDATE_DRAFT("修改草稿"),
    SUBMIT("送出審核"),
    APPROVE("核准"),
    REJECT("退回"),
    RESUBMIT("重新送審"),
    START_PURCHASING("開始採購"),
    COMPLETE("完成採購"),
    CANCEL("取消");

    private final String displayName;

    PurchaseRequestAction(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
