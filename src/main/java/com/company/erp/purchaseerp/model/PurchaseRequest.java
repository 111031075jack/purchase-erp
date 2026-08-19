package com.company.erp.purchaseerp.model;

import lombok.Value;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Value
public class PurchaseRequest {
    long id;
    String requestNo;

    long requesterId;
    String requesterUsername;
    String requesterDisplayName;

    long departmentId;
    String departmentCode;
    String departmentName;

    LocalDate requestDate;
    LocalDate neededByDate;
    String purpose;
    String remark;

    String currencyCode;
    BigDecimal estimatedTotal;
    PurchaseRequestStatus status;
    int versionNo;

    LocalDateTime submittedAt;
    LocalDateTime approvedAt;
    LocalDateTime completedAt;
    LocalDateTime cancelledAt;
    LocalDateTime createdAt;
    LocalDateTime updatedAt;
}
