package com.company.erp.purchaseerp.model;
import lombok.Value;import java.math.BigDecimal;
@Value public class PurchaseReceiptException {
 long requestId;long requestItemId;String requestNo;String itemCode;String itemName;String warehouseName;
 BigDecimal orderedQuantity;BigDecimal cumulativeReceived;BigDecimal remainingQuantity;
 BigDecimal rejectedQuantity;String exceptionType;String resolutionStatus;
}
