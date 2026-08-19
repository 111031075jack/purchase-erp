package com.company.erp.purchaseerp.model;

import lombok.Value;

@Value
public class Department {
    long id;
    String code;
    String name;
    boolean active;
}