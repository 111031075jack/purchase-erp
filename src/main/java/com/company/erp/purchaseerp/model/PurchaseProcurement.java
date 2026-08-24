package com.company.erp.purchaseerp.model;

import lombok.Value;
import java.time.LocalDate;

@Value
public class PurchaseProcurement {
    long id;
    long purchaseRequestId;
    String purchaseOrderNo;
    String supplierName;
    long warehouseId;
    String warehouseCode;
    String warehouseName;
    LocalDate expectedDeliveryDate;
    String procurementNote;
    String handledByDisplayName;
}
