package com.company.erp.purchaseerp.model;

import lombok.Value;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Value
public class PurchaseRequestItem {
    long id;
    long purchaseRequestId;
    int lineNo;

    String itemName;
    String specification;
    BigDecimal quantity;
    String unit;
    BigDecimal estimatedUnitPrice;
    BigDecimal estimatedAmount;

    String suggestedSupplier;
    String remark;
    LocalDateTime createdAt;
    LocalDateTime updatedAt;
}
