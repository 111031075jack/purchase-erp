package com.company.erp.purchaseerp.model;
public enum MaterialRequestStatus {DRAFT("草稿"),SUBMITTED("已提交"),REJECTED("已退回"),ISSUING("發料處理中"),COMPLETED("已完成"),CANCELLED("已作廢");private final String displayName;MaterialRequestStatus(String v){displayName=v;}public String getDisplayName(){return displayName;}}
