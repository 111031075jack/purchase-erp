package com.company.erp.purchaseerp.model;

import lombok.Getter;
import lombok.Setter;
import java.math.BigDecimal;

@Getter
public class PurchaseReceiptItem {
    private final long requestItemId;
    private final long catalogItemId;
    private final int lineNo;
    private final String itemCode;
    private final String itemName;
    private final String specification;
    private final String unit;
    private final BigDecimal orderedQuantity;
    private final BigDecimal cumulativeReceivedQuantity;
    private final BigDecimal remainingQuantity;
    @Setter private BigDecimal receivedQuantity;
    @Setter private BigDecimal rejectedQuantity=BigDecimal.ZERO;
    @Setter private String note;

    public PurchaseReceiptItem(long requestItemId,long catalogItemId,int lineNo,String itemCode,String itemName,
                               String specification,String unit,BigDecimal orderedQuantity,
                               BigDecimal cumulativeReceivedQuantity,BigDecimal remainingQuantity){
        this.requestItemId=requestItemId;this.catalogItemId=catalogItemId;this.lineNo=lineNo;
        this.itemCode=itemCode;this.itemName=itemName;this.specification=specification;this.unit=unit;
        this.orderedQuantity=orderedQuantity;this.cumulativeReceivedQuantity=cumulativeReceivedQuantity;
        this.remainingQuantity=remainingQuantity;this.receivedQuantity=remainingQuantity;
    }
    public BigDecimal getAcceptedQuantity(){
        if(receivedQuantity==null||rejectedQuantity==null)return null;
        return receivedQuantity.subtract(rejectedQuantity);
    }
}
