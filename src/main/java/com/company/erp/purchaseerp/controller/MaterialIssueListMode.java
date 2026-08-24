package com.company.erp.purchaseerp.controller;

import com.company.erp.purchaseerp.model.MaterialRequestStatus;

public enum MaterialIssueListMode {
    PENDING("待發料單", MaterialRequestStatus.SUBMITTED),
    ISSUING("發料處理中", MaterialRequestStatus.ISSUING),
    COMPLETED("已完成發料", MaterialRequestStatus.COMPLETED);

    private final String title;
    private final MaterialRequestStatus status;

    MaterialIssueListMode(String title, MaterialRequestStatus status) {
        this.title = title;
        this.status = status;
    }

    public String getTitle() { return title; }
    public MaterialRequestStatus getStatus() { return status; }
}
