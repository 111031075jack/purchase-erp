package com.company.erp.purchaseerp.controller;
import com.company.erp.purchaseerp.model.MaterialRequestStatus;
public enum MaterialRequestListMode {
 MY("我的領料單",true,null),REJECTED("退回待修改",true,MaterialRequestStatus.REJECTED),QUERY("領料單查詢",false,null);
 private final String title;private final boolean onlyMine;private final MaterialRequestStatus fixedStatus;
 MaterialRequestListMode(String title,boolean onlyMine,MaterialRequestStatus fixedStatus){this.title=title;this.onlyMine=onlyMine;this.fixedStatus=fixedStatus;}
 public String getTitle(){return title;}public boolean isOnlyMine(){return onlyMine;}public MaterialRequestStatus getFixedStatus(){return fixedStatus;}
}
