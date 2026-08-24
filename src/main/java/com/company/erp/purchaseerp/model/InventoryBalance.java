package com.company.erp.purchaseerp.model;
import lombok.Value;
import java.math.BigDecimal;
@Value public class InventoryBalance {
    long warehouseId; String warehouseCode; String warehouseName;
    long catalogItemId; String itemCode; String itemName; String specification; String unit;
    BigDecimal quantityOnHand;
}
