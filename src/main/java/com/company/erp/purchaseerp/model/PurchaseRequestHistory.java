package com.company.erp.purchaseerp.model;

import lombok.Value;
import java.time.LocalDateTime;

@Value
public class PurchaseRequestHistory {
    long id;
    String actionByDisplayName;
    String actionCode;
    String fromStatus;
    String toStatus;
    String comment;
    LocalDateTime actionAt;
}
