package com.company.erp.purchaseerp.repository;

import com.company.erp.purchaseerp.database.DatabaseConnection;
import com.company.erp.purchaseerp.model.*;
import java.sql.*;
import java.util.*;
import java.math.BigDecimal;

public class InventoryRepository {
    public void importOpeningBalances(List<OpeningBalanceRow> rows,User user,String batchReference)throws SQLException{
        if(!user.isAdmin())throw new IllegalStateException("只有系統管理員可以匯入期初庫存");
        if(rows==null||rows.isEmpty())throw new IllegalArgumentException("沒有可匯入的資料");
        if(rows.stream().anyMatch(r->!r.isValid()))throw new IllegalArgumentException("預覽中仍有錯誤資料，請先修正 Excel");
        String warehouseSql="SELECT id FROM warehouses WHERE warehouse_code=? AND active=TRUE";
        String itemSql="SELECT id FROM catalog_items WHERE item_code=? AND active=TRUE";
        String existingSql="""
                SELECT COUNT(*) FROM inventory_transactions
                WHERE warehouse_id=? AND catalog_item_id=? AND transaction_type='OPENING_BALANCE'
                """;
        String balanceSql="""
                INSERT INTO inventory_balances(warehouse_id,catalog_item_id,quantity_on_hand) VALUES(?,?,?)
                ON DUPLICATE KEY UPDATE quantity_on_hand=VALUES(quantity_on_hand)
                """;
        String transactionSql="""
                INSERT INTO inventory_transactions(warehouse_id,catalog_item_id,transaction_type,quantity_change,
                    quantity_after,reference_type,reference_no,remark,operated_by_user_id,operated_by_username,operated_by_display_name)
                VALUES(?,?,'OPENING_BALANCE',?,?,'OPENING_IMPORT',?,?,?,?,?)
                """;
        try(Connection c=DatabaseConnection.getConnection()){c.setAutoCommit(false);try{
            for(OpeningBalanceRow row:rows){long warehouseId=findId(c,warehouseSql,row.getWarehouseCode(),"第 "+row.getRowNumber()+" 列找不到啟用倉庫："+row.getWarehouseCode());long itemId=findId(c,itemSql,row.getItemCode(),"第 "+row.getRowNumber()+" 列找不到啟用品項："+row.getItemCode());
                try(PreparedStatement s=c.prepareStatement(existingSql)){s.setLong(1,warehouseId);s.setLong(2,itemId);try(ResultSet r=s.executeQuery()){r.next();if(r.getInt(1)>0)throw new IllegalStateException("第 "+row.getRowNumber()+" 列已匯入過期初庫存："+row.getWarehouseCode()+" / "+row.getItemCode());}}
                try(PreparedStatement s=c.prepareStatement(balanceSql)){s.setLong(1,warehouseId);s.setLong(2,itemId);s.setBigDecimal(3,row.getQuantity());s.executeUpdate();}
                try(PreparedStatement s=c.prepareStatement(transactionSql)){s.setLong(1,warehouseId);s.setLong(2,itemId);s.setBigDecimal(3,row.getQuantity());s.setBigDecimal(4,row.getQuantity());s.setString(5,batchReference);s.setString(6,row.getRemark());s.setLong(7,user.getId());s.setString(8,user.getUsername());s.setString(9,user.getDisplayName());s.executeUpdate();}
            }c.commit();
        }catch(SQLException|RuntimeException e){c.rollback();throw e;}}
    }
    private long findId(Connection c,String sql,String code,String error)throws SQLException{try(PreparedStatement s=c.prepareStatement(sql)){s.setString(1,code);try(ResultSet r=s.executeQuery()){if(!r.next())throw new IllegalArgumentException(error);return r.getLong(1);}}}
    public List<InventoryBalance> searchBalances(String keyword)throws SQLException{
        String normalized=keyword==null?"":keyword.trim();String like="%"+normalized+"%";
        String sql="""
                SELECT w.id warehouse_id,w.warehouse_code,w.warehouse_name,c.id catalog_item_id,
                       c.item_code,c.item_name,c.specification,c.unit,COALESCE(b.quantity_on_hand,0) quantity_on_hand
                FROM warehouses w CROSS JOIN catalog_items c
                LEFT JOIN inventory_balances b ON b.warehouse_id=w.id AND b.catalog_item_id=c.id
                WHERE w.active=TRUE AND c.active=TRUE
                  AND (?='' OR c.item_code LIKE ? OR c.item_name LIKE ? OR c.specification LIKE ? OR w.warehouse_name LIKE ?)
                ORDER BY c.item_code,w.warehouse_code
                """;
        List<InventoryBalance> result=new ArrayList<>();try(Connection c=DatabaseConnection.getConnection();PreparedStatement s=c.prepareStatement(sql)){
            s.setString(1,normalized);for(int i=2;i<=5;i++)s.setString(i,like);try(ResultSet r=s.executeQuery()){while(r.next())result.add(new InventoryBalance(
                    r.getLong("warehouse_id"),r.getString("warehouse_code"),r.getString("warehouse_name"),r.getLong("catalog_item_id"),
                    r.getString("item_code"),r.getString("item_name"),r.getString("specification"),r.getString("unit"),r.getBigDecimal("quantity_on_hand")));}}
        return result;
    }
    public List<InventoryTransaction> searchTransactions(String keyword)throws SQLException{
        String normalized=keyword==null?"":keyword.trim();String like="%"+normalized+"%";
        String sql="""
                SELECT t.id,w.warehouse_name,c.item_code,c.item_name,t.transaction_type,t.quantity_change,
                       t.quantity_after,t.reference_no,t.remark,t.operated_by_display_name,t.transaction_at
                FROM inventory_transactions t JOIN warehouses w ON w.id=t.warehouse_id JOIN catalog_items c ON c.id=t.catalog_item_id
                WHERE (?='' OR c.item_code LIKE ? OR c.item_name LIKE ? OR t.reference_no LIKE ? OR w.warehouse_name LIKE ? OR t.transaction_type LIKE ?)
                ORDER BY t.transaction_at DESC,t.id DESC
                """;
        List<InventoryTransaction> result=new ArrayList<>();try(Connection c=DatabaseConnection.getConnection();PreparedStatement s=c.prepareStatement(sql)){
            s.setString(1,normalized);for(int i=2;i<=6;i++)s.setString(i,like);try(ResultSet r=s.executeQuery()){while(r.next())result.add(new InventoryTransaction(
                    r.getLong("id"),r.getString("warehouse_name"),r.getString("item_code"),r.getString("item_name"),r.getString("transaction_type"),
                    r.getBigDecimal("quantity_change"),r.getBigDecimal("quantity_after"),r.getString("reference_no"),r.getString("remark"),
                    r.getString("operated_by_display_name"),r.getTimestamp("transaction_at").toLocalDateTime()));}}
        return result;
    }
    public List<Warehouse> findWarehouses()throws SQLException{
        List<Warehouse> result=new ArrayList<>();String sql="SELECT id,warehouse_code,warehouse_name,active FROM warehouses ORDER BY warehouse_code";
        try(Connection c=DatabaseConnection.getConnection();PreparedStatement s=c.prepareStatement(sql);ResultSet r=s.executeQuery()){
            while(r.next())result.add(new Warehouse(r.getLong("id"),r.getString("warehouse_code"),r.getString("warehouse_name"),r.getBoolean("active")));}return result;
    }
    public void createWarehouse(String code,String name)throws SQLException{
        String c=required(code,"請輸入倉庫代碼").toUpperCase(Locale.ROOT);String n=required(name,"請輸入倉庫名稱");
        if(!c.matches("[A-Z0-9_-]{2,30}"))throw new IllegalArgumentException("倉庫代碼限 2～30 個英數字、底線或連字號");
        try(Connection conn=DatabaseConnection.getConnection();PreparedStatement s=conn.prepareStatement("INSERT INTO warehouses(warehouse_code,warehouse_name) VALUES(?,?)")){s.setString(1,c);s.setString(2,n);s.executeUpdate();}
    }
    public void changeWarehouseStatus(long id,boolean active)throws SQLException{
        try(Connection c=DatabaseConnection.getConnection();PreparedStatement s=c.prepareStatement("UPDATE warehouses SET active=? WHERE id=?")){s.setBoolean(1,active);s.setLong(2,id);s.executeUpdate();}
    }
    private String required(String value,String message){String v=value==null?"":value.trim();if(v.isEmpty())throw new IllegalArgumentException(message);return v;}
}
