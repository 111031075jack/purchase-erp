package com.company.erp.purchaseerp.model;

import lombok.Value;

import java.math.BigDecimal;

@Value
public class CatalogImportRow {
    int excelRowNumber;
    String itemCode;
    String itemName;
    String category;
    String specification;
    String unit;
    BigDecimal referenceUnitPrice;
    String remark;
    CatalogImportStatus status;
    String message;

    public CatalogImportRow withStatus(
            CatalogImportStatus newStatus,
            String newMessage
    ) {
        return new CatalogImportRow(
                excelRowNumber, itemCode, itemName, category,
                specification, unit, referenceUnitPrice, remark,
                newStatus, newMessage
        );
    }
}
