package com.company.erp.purchaseerp.model;

public enum CatalogImportStatus {
    READY("可匯入"),
    DUPLICATE("已存在"),
    ERROR("資料錯誤");

    private final String displayName;

    CatalogImportStatus(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
