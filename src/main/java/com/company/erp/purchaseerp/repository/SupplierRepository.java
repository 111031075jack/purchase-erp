package com.company.erp.purchaseerp.repository;

import com.company.erp.purchaseerp.database.DatabaseConnection;
import com.company.erp.purchaseerp.model.Supplier;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class SupplierRepository {

    public List<Supplier> search(
            String keyword,
            boolean includeInactive
    ) throws SQLException {
        String sql = """
                SELECT
                    id, supplier_code, supplier_name, tax_id,
                    contact_person, phone, email, address, remark,
                    active, created_at, updated_at
                FROM suppliers
                WHERE (? = TRUE OR active = TRUE)
                  AND (
                      ? = ''
                      OR LOWER(supplier_code) LIKE ?
                      OR LOWER(supplier_name) LIKE ?
                      OR LOWER(COALESCE(tax_id, '')) LIKE ?
                      OR LOWER(COALESCE(contact_person, '')) LIKE ?
                  )
                ORDER BY supplier_code
                """;

        String normalized = keyword == null
                ? ""
                : keyword.trim().toLowerCase(java.util.Locale.ROOT);
        String like = "%" + normalized + "%";
        List<Supplier> suppliers = new ArrayList<>();

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setBoolean(1, includeInactive);
            statement.setString(2, normalized);
            for (int index = 3; index <= 6; index++) {
                statement.setString(index, like);
            }

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    suppliers.add(mapSupplier(resultSet));
                }
            }
        }

        return suppliers;
    }

    public List<Supplier> findAll() throws SQLException {
        String sql = """
                SELECT
                    id,
                    supplier_code,
                    supplier_name,
                    tax_id,
                    contact_person,
                    phone,
                    email,
                    address,
                    remark,
                    active,
                    created_at,
                    updated_at
                FROM suppliers
                ORDER BY supplier_code
                """;

        List<Supplier> suppliers = new ArrayList<>();

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {

            while (resultSet.next()) {
                suppliers.add(mapSupplier(resultSet));
            }
        }

        return suppliers;
    }

    public List<Supplier> findAllActive() throws SQLException {
        return findAll()
                .stream()
                .filter(Supplier::isActive)
                .toList();
    }

    public Optional<Supplier> findByCode(String supplierCode)
            throws SQLException {
        String sql = """
                SELECT
                    id,
                    supplier_code,
                    supplier_name,
                    tax_id,
                    contact_person,
                    phone,
                    email,
                    address,
                    remark,
                    active,
                    created_at,
                    updated_at
                FROM suppliers
                WHERE supplier_code = ?
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, supplierCode);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (!resultSet.next()) {
                    return Optional.empty();
                }

                return Optional.of(mapSupplier(resultSet));
            }
        }
    }

    public long insert(
            String code,
            String name,
            String taxId,
            String contactPerson,
            String phone,
            String email,
            String address,
            String remark
    ) throws SQLException {
        String sql = """
                INSERT INTO suppliers (
                    supplier_code, supplier_name, tax_id,
                    contact_person, phone, email, address, remark
                )
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     sql,
                     java.sql.Statement.RETURN_GENERATED_KEYS
             )) {
            statement.setString(1, code);
            statement.setString(2, name);
            setNullable(statement, 3, taxId);
            setNullable(statement, 4, contactPerson);
            setNullable(statement, 5, phone);
            setNullable(statement, 6, email);
            setNullable(statement, 7, address);
            setNullable(statement, 8, remark);

            if (statement.executeUpdate() != 1) {
                throw new SQLException("新增供應商失敗");
            }

            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("無法取得新供應商 ID");
                }
                return keys.getLong(1);
            }
        }
    }

    public void update(
            long id,
            String name,
            String taxId,
            String contactPerson,
            String phone,
            String email,
            String address,
            String remark
    ) throws SQLException {
        String sql = """
                UPDATE suppliers
                SET supplier_name = ?, tax_id = ?, contact_person = ?,
                    phone = ?, email = ?, address = ?, remark = ?
                WHERE id = ?
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, name);
            setNullable(statement, 2, taxId);
            setNullable(statement, 3, contactPerson);
            setNullable(statement, 4, phone);
            setNullable(statement, 5, email);
            setNullable(statement, 6, address);
            setNullable(statement, 7, remark);
            statement.setLong(8, id);

            if (statement.executeUpdate() != 1) {
                throw new SQLException("找不到要修改的供應商");
            }
        }
    }

    public int countActiveCatalogItems(long supplierId)
            throws SQLException {
        String sql = """
                SELECT COUNT(*)
                FROM catalog_items
                WHERE default_supplier_id = ?
                  AND active = TRUE
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, supplierId);
            try (ResultSet resultSet = statement.executeQuery()) {
                resultSet.next();
                return resultSet.getInt(1);
            }
        }
    }

    public void updateActiveStatus(long id, boolean active)
            throws SQLException {
        String sql = """
                UPDATE suppliers SET active = ? WHERE id = ?
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setBoolean(1, active);
            statement.setLong(2, id);
            if (statement.executeUpdate() != 1) {
                throw new SQLException("找不到要更新的供應商");
            }
        }
    }

    private Supplier mapSupplier(ResultSet resultSet)
            throws SQLException {
        return new Supplier(
                resultSet.getLong("id"),
                resultSet.getString("supplier_code"),
                resultSet.getString("supplier_name"),
                resultSet.getString("tax_id"),
                resultSet.getString("contact_person"),
                resultSet.getString("phone"),
                resultSet.getString("email"),
                resultSet.getString("address"),
                resultSet.getString("remark"),
                resultSet.getBoolean("active"),
                resultSet.getTimestamp("created_at").toLocalDateTime(),
                resultSet.getTimestamp("updated_at").toLocalDateTime()
        );
    }

    private void setNullable(
            PreparedStatement statement,
            int index,
            String value
    ) throws SQLException {
        if (value == null || value.isBlank()) {
            statement.setNull(index, java.sql.Types.VARCHAR);
        } else {
            statement.setString(index, value);
        }
    }
}
