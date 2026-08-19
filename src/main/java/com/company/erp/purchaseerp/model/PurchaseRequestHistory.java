package com.company.erp.purchaseerp.model;

import lombok.Value;

import java.time.LocalDateTime;

@Value
public class PurchaseRequestHistory {
    long id;
    long purchaseRequestId;

    long actionByUserId;
    String actionByUsername;
    String actionByDisplayName;

    PurchaseRequestAction action;
    PurchaseRequestStatus fromStatus;
    PurchaseRequestStatus toStatus;
    String comment;
    LocalDateTime actionAt;
}
