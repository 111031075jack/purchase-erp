package com.company.erp.purchaseerp.model;
import lombok.Value;
import java.math.BigDecimal;
@Value public class OpeningBalanceRow {
    int rowNumber; String warehouseCode; String itemCode; BigDecimal quantity; String remark; String validationMessage;
    public boolean isValid(){return validationMessage==null||validationMessage.isBlank();}
}
