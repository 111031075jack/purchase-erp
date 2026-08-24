package com.company.erp.purchaseerp.model;

import lombok.Value;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Value
public class CatalogItem {
    long id;
    String itemCode;
    String itemName;
    String category;
    String specification;
    String unit;
    BigDecimal referenceUnitPrice;
    String currencyCode;

    Long productTypeId;
    String productTypeCode;
    String productTypeName;
    String categoryPath;
    String categoryOneDisplay;
    String categoryTwoDisplay;
    String categoryThreeDisplay;
    Long categoryLevelOneId;
    Long categoryLevelTwoId;
    Long categoryLevelThreeId;
    Long purchaseUnitId;
    Long conversionUnitId;
    String purchaseUnitName;
    String conversionUnitDisplay;

    Long defaultSupplierId;
    String defaultSupplierCode;
    String defaultSupplierName;

    String remark;
    boolean active;
    LocalDateTime createdAt;
    LocalDateTime updatedAt;
}
