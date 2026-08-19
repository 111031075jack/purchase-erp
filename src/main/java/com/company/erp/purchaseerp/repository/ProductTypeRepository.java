package com.company.erp.purchaseerp.repository;
import com.company.erp.purchaseerp.database.DatabaseConnection;
import com.company.erp.purchaseerp.model.ProductType;
import java.sql.*; import java.util.*;
public class ProductTypeRepository {
 public List<ProductType> findAll() throws SQLException { List<ProductType> values=new ArrayList<>();
  try(Connection c=DatabaseConnection.getConnection(); PreparedStatement s=c.prepareStatement("SELECT id,type_code,type_name,lot_tracking_required,expiry_tracking_required,active FROM product_types ORDER BY type_code"); ResultSet r=s.executeQuery()){
   while(r.next()) values.add(new ProductType(r.getLong(1),r.getString(2),r.getString(3),r.getBoolean(4),r.getBoolean(5),r.getBoolean(6))); } return values; }
 public void update(long id,String name,boolean lot,boolean expiry) throws SQLException { try(Connection c=DatabaseConnection.getConnection();PreparedStatement s=c.prepareStatement("UPDATE product_types SET type_name=?,lot_tracking_required=?,expiry_tracking_required=? WHERE id=?")){s.setString(1,name);s.setBoolean(2,lot);s.setBoolean(3,expiry);s.setLong(4,id);s.executeUpdate();}}
}
