package com.company.erp.purchaseerp.model;

import lombok.Value;

import java.math.BigDecimal;

@Value
public class CatalogImportRow {
    int excelRowNumber;
    String itemCode;
    String itemName;
    String category;
    String specification;
    String unit;
    String categoryOneCode;
    String categoryTwoCode;
    String categoryThreeCode;
    String conversionUnitCode;
    BigDecimal referenceUnitPrice;
    String remark;
    Long productTypeId;
    Long categoryOneId;
    Long categoryTwoId;
    Long categoryThreeId;
    Long purchaseUnitId;
    Long conversionUnitId;
    CatalogImportStatus status;
    String message;

    public CatalogImportRow withStatus(
            CatalogImportStatus newStatus,
            String newMessage
    ) {
        return new CatalogImportRow(
                excelRowNumber, itemCode, itemName, category,
                specification, unit, categoryOneCode, categoryTwoCode,
                categoryThreeCode, conversionUnitCode, referenceUnitPrice, remark,
                productTypeId, categoryOneId, categoryTwoId, categoryThreeId,
                purchaseUnitId, conversionUnitId,
                newStatus, newMessage
        );
    }

    public CatalogImportRow withReferences(Long typeId,Long oneId,Long twoId,
            Long threeId,Long purchaseId,Long conversionId,
            CatalogImportStatus newStatus,String newMessage){
        return new CatalogImportRow(excelRowNumber,itemCode,itemName,category,
                specification,unit,categoryOneCode,categoryTwoCode,categoryThreeCode,
                conversionUnitCode,referenceUnitPrice,remark,typeId,oneId,twoId,threeId,
                purchaseId,conversionId,newStatus,newMessage);
    }
}
