package com.company.erp.purchaseerp.model;

import lombok.Value;
import java.math.BigDecimal;

@Value
public class PurchaseRequestItem {
    long id;
    Long catalogItemId;
    int lineNo;
    String itemCode;
    String itemName;
    String specification;
    BigDecimal quantity;
    String unit;
    BigDecimal estimatedUnitPrice;
    BigDecimal estimatedAmount;
    String suggestedSupplier;
    String remark;
}
