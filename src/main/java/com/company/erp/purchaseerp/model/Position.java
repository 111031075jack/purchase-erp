package com.company.erp.purchaseerp.model;

import lombok.Value;

@Value
public class Position {
    long id;
    String code;
    String name;
    int levelOrder;
    boolean active;
}