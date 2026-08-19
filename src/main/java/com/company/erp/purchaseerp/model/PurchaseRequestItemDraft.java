package com.company.erp.purchaseerp.model;

import lombok.Value;

import java.math.BigDecimal;

@Value
public class PurchaseRequestItemDraft {
    Long catalogItemId;
    String itemCode;
    String itemName;
    String specification;
    BigDecimal quantity;
    String unit;
    BigDecimal estimatedUnitPrice;
    String suggestedSupplier;
    String remark;
}
