package com.company.erp.purchaseerp.controller;

import com.company.erp.purchaseerp.model.PurchaseRequestStatus;

public enum PurchaseRequestListMode {
    MANAGEMENT("請購單管理", "集中查詢全部狀態；自己的草稿可提交，退回單可修改後重新送出", null),
    REVIEW_CENTER("審核中心", "查看全部審核進度，並可依狀態篩選；一般審核者不可審核本人資料", null),
    DRAFT("草稿請購單", "管理尚未送出的請購草稿", PurchaseRequestStatus.DRAFT),
    SUBMITTED("已送出的請購單", "查看正在等待審核的請購單", PurchaseRequestStatus.SUBMITTED),
    REJECTED("退回待修改", "查看審核退回、等待修改的請購單", PurchaseRequestStatus.REJECTED),
    QUERY("請購單查詢", "查詢所有請購單；此頁不提供狀態操作", null),
    APPROVAL("待審核請購單", "審核已送出的請購單", PurchaseRequestStatus.SUBMITTED),
    APPROVED("已核准請購單", "查看等待採購處理的請購單", PurchaseRequestStatus.APPROVED),
    PURCHASING("採購處理中", "查看正在採購處理的請購單", PurchaseRequestStatus.PURCHASING),
    COMPLETED("已完成請購單", "查看已完成的請購資料", PurchaseRequestStatus.COMPLETED);

    private final String title;
    private final String description;
    private final PurchaseRequestStatus fixedStatus;

    PurchaseRequestListMode(String title, String description, PurchaseRequestStatus fixedStatus) {
        this.title = title; this.description = description; this.fixedStatus = fixedStatus;
    }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public PurchaseRequestStatus getFixedStatus() { return fixedStatus; }
}
