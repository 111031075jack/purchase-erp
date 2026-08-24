package com.company.erp.purchaseerp.model;
import lombok.Value;
import java.math.BigDecimal;
import java.time.LocalDateTime;
@Value public class InventoryTransaction {
    long id; String warehouseName; String itemCode; String itemName; String transactionType;
    BigDecimal quantityChange; BigDecimal quantityAfter; String referenceNo; String remark;
    String operatedByDisplayName; LocalDateTime transactionAt;
}
