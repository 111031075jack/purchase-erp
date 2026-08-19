package com.company.erp.purchaseerp.model;

import lombok.Value;

import java.util.List;

@Value
public class CatalogImportPreview {
    List<CatalogImportRow> rows;
    int readyCount;
    int duplicateCount;
    int errorCount;
}
