package com.company.erp.purchaseerp.model;

import lombok.Value;

@Value
public class ProductCategory {
    long id;
    String code;
    String name;
    int level;
    Long parentId;
    String parentCode;
    String parentName;
    boolean active;

    public String getDisplayName() {
        return code + " - " + (name != null && name.startsWith("待補名稱")
                ? "⚠ 無對照" : name);
    }
}
