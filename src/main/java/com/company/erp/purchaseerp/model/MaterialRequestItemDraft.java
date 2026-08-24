package com.company.erp.purchaseerp.model;
import lombok.Value;import java.math.BigDecimal;
@Value public class MaterialRequestItemDraft {long catalogItemId;String itemCode;String itemName;String specification;String unit;BigDecimal requestedQuantity;BigDecimal availableQuantity;String remark;}
