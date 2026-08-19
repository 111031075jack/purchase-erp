package com.company.erp.purchaseerp.model;

import lombok.Value;

@Value
public class MeasurementUnit {
    long id;
    String code;
    String name;
    boolean active;

    public String getDisplayName() {
        return code + " - " + name;
    }
}
