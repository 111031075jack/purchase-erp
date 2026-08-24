package com.company.erp.purchaseerp.model;

public enum PurchaseRequestStatus {
    DRAFT("草稿"),
    SUBMITTED("已送審"),
    APPROVED("已核准"),
    REJECTED("已退回"),
    PURCHASING("採購處理中"),
    RECEIVING("驗收入庫中"),
    COMPLETED("已完成"),
    CANCELLED("已取消");

    private final String displayName;

    PurchaseRequestStatus(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
