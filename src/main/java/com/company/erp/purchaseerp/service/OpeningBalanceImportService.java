package com.company.erp.purchaseerp.service;

import com.company.erp.purchaseerp.model.OpeningBalanceRow;
import org.apache.poi.ss.usermodel.*;
import java.io.*;
import java.math.BigDecimal;
import java.util.*;

public class OpeningBalanceImportService {
 public List<OpeningBalanceRow> preview(File file)throws IOException{
  List<OpeningBalanceRow> rows=new ArrayList<>();Set<String> seen=new HashSet<>();DataFormatter formatter=new DataFormatter();
  try(Workbook workbook=WorkbookFactory.create(file)){Sheet sheet=workbook.getSheetAt(0);Row header=sheet.getRow(sheet.getFirstRowNum());
   Map<String,Integer> columns=new HashMap<>();for(Cell cell:header)columns.put(formatter.formatCellValue(cell).trim().toLowerCase(Locale.ROOT),cell.getColumnIndex());
   int warehouseCol=requiredColumn(columns,"warehouse_code","倉庫代碼");int itemCol=requiredColumn(columns,"item_code","品項代碼");int quantityCol=requiredColumn(columns,"opening_quantity","期初數量");Integer remarkCol=optionalColumn(columns,"remark","備註");
   for(int i=header.getRowNum()+1;i<=sheet.getLastRowNum();i++){Row row=sheet.getRow(i);if(row==null)continue;
    String warehouse=value(row,warehouseCol,formatter).toUpperCase(Locale.ROOT);String item=value(row,itemCol,formatter).toUpperCase(Locale.ROOT);String quantityText=value(row,quantityCol,formatter);String remark=remarkCol==null?null:value(row,remarkCol,formatter);
    if(warehouse.isBlank()&&item.isBlank()&&quantityText.isBlank())continue;String error=null;BigDecimal quantity=null;
    if(warehouse.isBlank())error="缺少倉庫代碼";else if(item.isBlank())error="缺少品項代碼";else try{quantity=new BigDecimal(quantityText.replace(",",""));if(quantity.compareTo(BigDecimal.ZERO)<=0)error="期初數量必須大於 0";else if(quantity.stripTrailingZeros().scale()>3)error="數量最多 3 位小數";}catch(Exception e){error="期初數量格式錯誤";}
    String key=warehouse+"|"+item;if(error==null&&!seen.add(key))error="檔案內倉庫與品項重複";
    rows.add(new OpeningBalanceRow(i+1,warehouse,item,quantity,blankToNull(remark),error));
   }
  }catch(IllegalArgumentException e){throw new IOException(e.getMessage(),e);}return rows;
 }
 private int requiredColumn(Map<String,Integer> c,String english,String chinese){Integer value=optionalColumn(c,english,chinese);if(value==null)throw new IllegalArgumentException("找不到欄位："+english+"（"+chinese+"）");return value;}
 private Integer optionalColumn(Map<String,Integer> c,String english,String chinese){Integer value=c.get(english.toLowerCase(Locale.ROOT));return value!=null?value:c.get(chinese.toLowerCase(Locale.ROOT));}
 private String value(Row row,int column,DataFormatter f){Cell cell=row.getCell(column,Row.MissingCellPolicy.RETURN_BLANK_AS_NULL);return cell==null?"":f.formatCellValue(cell).trim();}
 private String blankToNull(String v){return v==null||v.isBlank()?null:v.trim();}
}
