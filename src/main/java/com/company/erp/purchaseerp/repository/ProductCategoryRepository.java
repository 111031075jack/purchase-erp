package com.company.erp.purchaseerp.repository;

import com.company.erp.purchaseerp.database.DatabaseConnection;
import com.company.erp.purchaseerp.model.ProductCategory;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class ProductCategoryRepository {
    public List<ProductCategory> findAll() throws SQLException {
        String sql = """
                SELECT child.id, child.category_code, child.category_name,
                       child.category_level, child.parent_id, child.active,
                       parent.category_code parent_code,
                       parent.category_name parent_name
                FROM product_categories child
                LEFT JOIN product_categories parent ON parent.id = child.parent_id
                ORDER BY child.category_level, parent.category_code,
                         child.category_code
                """;
        List<ProductCategory> result = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rs = statement.executeQuery()) {
            while (rs.next()) result.add(map(rs));
        }
        return result;
    }

    public List<ProductCategory> findAllowedChildren(long parentId, int childLevel)
            throws SQLException {
        String joinColumn = childLevel == 2 ? "path.level_two_id" : "path.level_three_id";
        String parentColumn = childLevel == 2 ? "path.level_one_id" : "path.level_two_id";
        String sql = """
                SELECT DISTINCT child.id,child.category_code,child.category_name,
                       child.category_level,child.parent_id,child.active,
                       NULL parent_code,NULL parent_name
                FROM catalog_category_paths path
                JOIN product_categories child ON child.id=
                """ + joinColumn + " WHERE " + parentColumn + "=? AND path.active=TRUE AND child.active=TRUE ORDER BY child.category_code";
        List<ProductCategory> result=new ArrayList<>();
        try(Connection connection=DatabaseConnection.getConnection();PreparedStatement statement=connection.prepareStatement(sql)){
            statement.setLong(1,parentId);try(ResultSet rs=statement.executeQuery()){while(rs.next())result.add(map(rs));}
        }
        return result;
    }

    public java.util.Set<String> findActivePathKeys() throws SQLException {
        String sql="""
                SELECT one_value.category_code,two_value.category_code,three_value.category_code
                FROM catalog_category_paths path
                JOIN product_categories one_value ON one_value.id=path.level_one_id
                JOIN product_categories two_value ON two_value.id=path.level_two_id
                JOIN product_categories three_value ON three_value.id=path.level_three_id
                WHERE path.active=TRUE
                """;
        java.util.Set<String> result=new java.util.HashSet<>();
        try(Connection c=DatabaseConnection.getConnection();PreparedStatement s=c.prepareStatement(sql);ResultSet r=s.executeQuery()){
            while(r.next())result.add(r.getString(1)+"|"+
                    (r.getString(2)==null?"<NONE>":r.getString(2))+"|"+r.getString(3));
        }
        return result;
    }

    public boolean hasNoMiddlePath(long levelOneId) throws SQLException {
        String sql="SELECT 1 FROM catalog_category_paths WHERE level_one_id=? AND level_two_id IS NULL AND active=TRUE LIMIT 1";
        try(Connection c=DatabaseConnection.getConnection();PreparedStatement s=c.prepareStatement(sql)){
            s.setLong(1,levelOneId);try(ResultSet r=s.executeQuery()){return r.next();}
        }
    }

    public List<ProductCategory> findAllowedLevelThree(long levelOneId, Long levelTwoId)
            throws SQLException {
        String sql="""
                SELECT DISTINCT child.id,child.category_code,child.category_name,
                       child.category_level,child.parent_id,child.active,
                       NULL parent_code,NULL parent_name
                FROM catalog_category_paths path
                JOIN product_categories child ON child.id=path.level_three_id
                WHERE path.level_one_id=? AND
                """ + (levelTwoId==null?" path.level_two_id IS NULL ":" path.level_two_id=? ")+
                " AND path.active=TRUE AND child.active=TRUE ORDER BY child.category_code";
        List<ProductCategory> result=new ArrayList<>();
        try(Connection c=DatabaseConnection.getConnection();PreparedStatement s=c.prepareStatement(sql)){
            s.setLong(1,levelOneId);if(levelTwoId!=null)s.setLong(2,levelTwoId);
            try(ResultSet r=s.executeQuery()){while(r.next())result.add(map(r));}
        }return result;
    }

    public long insert(String code, String name, int level, Long parentId)
            throws SQLException {
        String sql = """
                INSERT INTO product_categories
                    (category_code, category_name, category_level, parent_id)
                VALUES (?, ?, ?, ?)
                """;
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, code); statement.setString(2, name);
            statement.setInt(3, level); setNullableLong(statement, 4, parentId);
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) throw new SQLException("無法取得分類 ID");
                return keys.getLong(1);
            }
        }
    }

    public void update(long id, String name) throws SQLException {
        executeUpdate("UPDATE product_categories SET category_name=? WHERE id=?",
                statement -> { statement.setString(1, name); statement.setLong(2, id); });
    }

    public void updateActive(long id, boolean active) throws SQLException {
        executeUpdate("UPDATE product_categories SET active=? WHERE id=?",
                statement -> { statement.setBoolean(1, active); statement.setLong(2, id); });
    }

    public int countActiveChildren(long id) throws SQLException {
        return count("SELECT COUNT(*) FROM product_categories WHERE parent_id=? AND active=TRUE", id);
    }

    public int countCatalogItems(long id) throws SQLException {
        return count("""
                SELECT COUNT(*) FROM catalog_items
                WHERE active=TRUE AND (category_level_one_id=?
                    OR category_level_two_id=? OR category_level_three_id=?)
                """, id, id, id);
    }

    private int count(String sql, long... ids) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            for (int i = 0; i < ids.length; i++) statement.setLong(i + 1, ids[i]);
            try (ResultSet rs = statement.executeQuery()) { rs.next(); return rs.getInt(1); }
        }
    }

    private void executeUpdate(String sql, SqlBinder binder) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            binder.bind(statement);
            if (statement.executeUpdate() != 1) throw new SQLException("找不到分類資料");
        }
    }

    private ProductCategory map(ResultSet rs) throws SQLException {
        return new ProductCategory(rs.getLong("id"), rs.getString("category_code"),
                rs.getString("category_name"), rs.getInt("category_level"),
                rs.getObject("parent_id", Long.class), rs.getString("parent_code"),
                rs.getString("parent_name"), rs.getBoolean("active"));
    }

    private void setNullableLong(PreparedStatement statement, int index, Long value)
            throws SQLException {
        if (value == null) statement.setNull(index, Types.BIGINT);
        else statement.setLong(index, value);
    }

    @FunctionalInterface private interface SqlBinder {
        void bind(PreparedStatement statement) throws SQLException;
    }
}
