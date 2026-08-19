package com.company.erp.purchaseerp.model;

import lombok.Value;

import java.time.LocalDateTime;

@Value
public class Supplier {
    long id;
    String supplierCode;
    String supplierName;
    String taxId;
    String contactPerson;
    String phone;
    String email;
    String address;
    String remark;
    boolean active;
    LocalDateTime createdAt;
    LocalDateTime updatedAt;
}
