package com.company.erp.purchaseerp.repository;

import com.company.erp.purchaseerp.database.DatabaseConnection;
import com.company.erp.purchaseerp.model.MeasurementUnit;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class MeasurementUnitRepository {
    public List<MeasurementUnit> findAll() throws SQLException {
        List<MeasurementUnit> result = new ArrayList<>();
        String sql = "SELECT id, unit_code, unit_name, active FROM measurement_units ORDER BY unit_code";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rs = statement.executeQuery()) {
            while (rs.next()) result.add(new MeasurementUnit(
                    rs.getLong("id"), rs.getString("unit_code"),
                    rs.getString("unit_name"), rs.getBoolean("active")));
        }
        return result;
    }

    public long insert(String code, String name) throws SQLException {
        String sql = "INSERT INTO measurement_units (unit_code, unit_name) VALUES (?, ?)";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, code); statement.setString(2, name); statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) throw new SQLException("無法取得單位 ID");
                return keys.getLong(1);
            }
        }
    }

    public void update(long id, String name) throws SQLException {
        update("UPDATE measurement_units SET unit_name=? WHERE id=?", statement -> {
            statement.setString(1, name); statement.setLong(2, id);
        });
    }

    public void updateActive(long id, boolean active) throws SQLException {
        update("UPDATE measurement_units SET active=? WHERE id=?", statement -> {
            statement.setBoolean(1, active); statement.setLong(2, id);
        });
    }

    public int countCatalogItems(long id) throws SQLException {
        String sql = """
                SELECT COUNT(*) FROM catalog_items
                WHERE active=TRUE AND (purchase_unit_id=? OR conversion_unit_id=?)
                """;
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id); statement.setLong(2, id);
            try (ResultSet rs = statement.executeQuery()) { rs.next(); return rs.getInt(1); }
        }
    }

    private void update(String sql, Binder binder) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            binder.bind(statement);
            if (statement.executeUpdate() != 1) throw new SQLException("找不到單位資料");
        }
    }

    @FunctionalInterface private interface Binder {
        void bind(PreparedStatement statement) throws SQLException;
    }
}
