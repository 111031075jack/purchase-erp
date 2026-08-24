package com.company.erp.purchaseerp.model;
import lombok.Value;import java.math.BigDecimal;
@Value public class MaterialRequestItem {int lineNo;String itemCode;String itemName;String specification;String unit;BigDecimal requestedQuantity;BigDecimal availableQuantitySnapshot;BigDecimal issuedQuantity;String remark;}
