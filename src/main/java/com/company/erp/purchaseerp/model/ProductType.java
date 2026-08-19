package com.company.erp.purchaseerp.model;
import lombok.Value;
@Value public class ProductType {
    long id; String code; String name; boolean lotTrackingRequired;
    boolean expiryTrackingRequired; boolean active;
    public String getDisplayName(){ return code + " - " + name; }
}
