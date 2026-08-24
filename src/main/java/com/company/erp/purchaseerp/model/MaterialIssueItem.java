package com.company.erp.purchaseerp.model;

import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
public class MaterialIssueItem {
    private final long itemId;
    private final long catalogItemId;
    private final int lineNo;
    private final String itemCode;
    private final String itemName;
    private final String specification;
    private final String unit;
    private final BigDecimal requestedQuantity;
    private final BigDecimal currentStock;
    @Setter private BigDecimal issueQuantity;

    public MaterialIssueItem(long itemId, long catalogItemId, int lineNo, String itemCode,
                             String itemName, String specification, String unit,
                             BigDecimal requestedQuantity, BigDecimal currentStock) {
        this.itemId = itemId;
        this.catalogItemId = catalogItemId;
        this.lineNo = lineNo;
        this.itemCode = itemCode;
        this.itemName = itemName;
        this.specification = specification;
        this.unit = unit;
        this.requestedQuantity = requestedQuantity;
        this.currentStock = currentStock;
        this.issueQuantity = requestedQuantity.min(currentStock);
    }
}
