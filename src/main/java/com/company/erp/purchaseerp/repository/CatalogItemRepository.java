package com.company.erp.purchaseerp.repository;

import com.company.erp.purchaseerp.database.DatabaseConnection;
import com.company.erp.purchaseerp.model.CatalogItem;
import com.company.erp.purchaseerp.model.CatalogImportRow;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.HashSet;
import java.util.Set;

public class CatalogItemRepository {

    private static final int LOOKUP_BATCH_SIZE = 500;

    public Set<String> findExistingItemCodes(Set<String> itemCodes)
            throws SQLException {
        Set<String> existingCodes = new HashSet<>();
        if (itemCodes == null || itemCodes.isEmpty()) return existingCodes;

        List<String> codes = new ArrayList<>(itemCodes);
        try (Connection connection = DatabaseConnection.getConnection()) {
            for (int start = 0; start < codes.size(); start += LOOKUP_BATCH_SIZE) {
                List<String> batch = codes.subList(
                        start,
                        Math.min(start + LOOKUP_BATCH_SIZE, codes.size())
                );
                String placeholders = String.join(",", java.util.Collections.nCopies(
                        batch.size(), "?"));
                String sql = "SELECT item_code FROM catalog_items WHERE item_code IN ("
                        + placeholders + ")";

                try (PreparedStatement statement = connection.prepareStatement(sql)) {
                    for (int index = 0; index < batch.size(); index++) {
                        statement.setString(index + 1, batch.get(index));
                    }
                    try (ResultSet resultSet = statement.executeQuery()) {
                        while (resultSet.next()) {
                            existingCodes.add(resultSet.getString("item_code"));
                        }
                    }
                }
            }
        }
        return existingCodes;
    }

    public int insertImportedItems(List<CatalogImportRow> rows)
            throws SQLException {
        if (rows == null || rows.isEmpty()) return 0;

        String sql = """
                INSERT IGNORE INTO catalog_items (
                    item_code, item_name, category, specification,
                    unit, reference_unit_price, currency_code,
                    default_supplier_id, remark, product_type_id,
                    category_level_one_id,category_level_two_id,category_level_three_id,
                    purchase_unit_id,conversion_unit_id
                )
                VALUES (?, ?, ?, ?, ?, ?, 'TWD', NULL, ?, ?, ?, ?, ?, ?, ?)
                """;

        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                for (CatalogImportRow row : rows) {
                    statement.setString(1, row.getItemCode());
                    statement.setString(2, row.getItemName());
                    setNullableString(statement, 3, row.getCategory());
                    setNullableString(statement, 4, row.getSpecification());
                    statement.setString(5, row.getUnit());
                    statement.setBigDecimal(6, row.getReferenceUnitPrice());
                    setNullableString(statement, 7, row.getRemark());
                    setNullableLong(statement,8,row.getProductTypeId());
                    setNullableLong(statement,9,row.getCategoryOneId());
                    setNullableLong(statement,10,row.getCategoryTwoId());
                    setNullableLong(statement,11,row.getCategoryThreeId());
                    setNullableLong(statement,12,row.getPurchaseUnitId());
                    setNullableLong(statement,13,row.getConversionUnitId());
                    statement.addBatch();
                }

                int inserted = 0;
                for (int result : statement.executeBatch()) {
                    if (result > 0 || result == java.sql.Statement.SUCCESS_NO_INFO) {
                        inserted++;
                    }
                }
                connection.commit();
                return inserted;
            } catch (SQLException exception) {
                connection.rollback();
                throw exception;
            } finally {
                connection.setAutoCommit(true);
            }
        }
    }

    public List<CatalogItem> searchActive(String keyword)
            throws SQLException {
        return search(keyword, false);
    }

    public List<CatalogItem> search(
            String keyword,
            boolean includeInactive
    ) throws SQLException {
        String sql = """
                SELECT
                    item.id,
                    item.item_code,
                    item.item_name,
                    item.category,
                    item.specification,
                    item.unit,
                    item.reference_unit_price,
                    item.currency_code,
                    item.product_type_id,
                    item.category_level_one_id,
                    item.category_level_two_id,
                    item.category_level_three_id,
                    item.purchase_unit_id,
                    item.conversion_unit_id,
                    product_type.type_code AS product_type_code,
                    product_type.type_name AS product_type_name,
                    CONCAT_WS(' / ',
                        CONCAT(category_one.category_code, ' - ', category_one.category_name),
                        CONCAT(category_two.category_code, ' - ', category_two.category_name),
                        CONCAT(category_three.category_code, ' - ', category_three.category_name)
                    ) AS category_path,
                    CASE WHEN category_one.id IS NULL THEN NULL
                         WHEN category_one.category_name LIKE '待補名稱%'
                         THEN CONCAT(category_one.category_code, ' - ⚠ 無對照')
                         ELSE CONCAT(category_one.category_code, ' - ', category_one.category_name)
                    END AS category_one_display,
                    CASE WHEN category_two.id IS NULL THEN '— 未細分'
                         WHEN category_two.category_name LIKE '待補名稱%'
                         THEN CONCAT(category_two.category_code, ' - ⚠ 無對照')
                         ELSE CONCAT(category_two.category_code, ' - ', category_two.category_name)
                    END AS category_two_display,
                    CASE WHEN category_three.id IS NULL THEN NULL
                         WHEN category_three.category_name LIKE '待補名稱%'
                         THEN CONCAT(category_three.category_code, ' - ⚠ 無對照')
                         ELSE CONCAT(category_three.category_code, ' - ', category_three.category_name)
                    END AS category_three_display,
                    purchase_unit.unit_name AS purchase_unit_name,
                    CONCAT(conversion_unit.unit_code, ' - ', conversion_unit.unit_name)
                        AS conversion_unit_display,
                    item.default_supplier_id,
                    supplier.supplier_code AS default_supplier_code,
                    supplier.supplier_name AS default_supplier_name,
                    item.remark,
                    item.active,
                    item.created_at,
                    item.updated_at
                FROM catalog_items item
                LEFT JOIN suppliers supplier
                    ON supplier.id = item.default_supplier_id
                LEFT JOIN product_types product_type ON product_type.id = item.product_type_id
                LEFT JOIN product_categories category_one ON category_one.id = item.category_level_one_id
                LEFT JOIN product_categories category_two ON category_two.id = item.category_level_two_id
                LEFT JOIN product_categories category_three ON category_three.id = item.category_level_three_id
                LEFT JOIN measurement_units purchase_unit ON purchase_unit.id = item.purchase_unit_id
                LEFT JOIN measurement_units conversion_unit ON conversion_unit.id = item.conversion_unit_id
                WHERE (? = TRUE OR item.active = TRUE)
                  AND (
                      ? = ''
                      OR LOWER(item.item_code) LIKE ?
                      OR LOWER(item.item_name) LIKE ?
                      OR LOWER(COALESCE(item.category, '')) LIKE ?
                      OR LOWER(COALESCE(item.specification, '')) LIKE ?
                      OR LOWER(COALESCE(supplier.supplier_name, '')) LIKE ?
                  )
                ORDER BY item.item_code
                """;

        String normalizedKeyword = keyword == null
                ? ""
                : keyword.trim().toLowerCase(Locale.ROOT);

        String likeKeyword = "%" + normalizedKeyword + "%";
        List<CatalogItem> items = new ArrayList<>();

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setBoolean(1, includeInactive);
            statement.setString(2, normalizedKeyword);

            for (int parameterIndex = 3;
                 parameterIndex <= 7;
                 parameterIndex++) {
                statement.setString(parameterIndex, likeKeyword);
            }

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    items.add(mapCatalogItem(resultSet));
                }
            }
        }

        return items;
    }

    public long insert(
            String itemCode,
            String itemName,
            String category,
            String specification,
            String unit,
            java.math.BigDecimal referenceUnitPrice,
            String currencyCode,
            Long defaultSupplierId,
            String remark
    ) throws SQLException {
        String sql = """
                INSERT INTO catalog_items (
                    item_code, item_name, category, specification,
                    unit, reference_unit_price, currency_code,
                    default_supplier_id, remark
                )
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     sql,
                     java.sql.Statement.RETURN_GENERATED_KEYS
             )) {

            setItemParameters(
                    statement,
                    itemCode,
                    itemName,
                    category,
                    specification,
                    unit,
                    referenceUnitPrice,
                    currencyCode,
                    defaultSupplierId,
                    remark
            );

            if (statement.executeUpdate() != 1) {
                throw new SQLException("新增品項失敗");
            }

            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("無法取得新品項 ID");
                }
                return keys.getLong(1);
            }
        }
    }

    public long insertWithReferences(
            String itemCode, String itemName, String productTypeName,
            String specification, String purchaseUnitCode,
            java.math.BigDecimal referenceUnitPrice, String currencyCode,
            Long defaultSupplierId, String remark, Long productTypeId,
            Long categoryOneId, Long categoryTwoId, Long categoryThreeId,
            Long purchaseUnitId, Long conversionUnitId
    ) throws SQLException {
        String sql = """
                INSERT INTO catalog_items (
                    item_code,item_name,category,specification,unit,
                    reference_unit_price,currency_code,default_supplier_id,remark,
                    product_type_id,category_level_one_id,category_level_two_id,
                    category_level_three_id,purchase_unit_id,conversion_unit_id
                ) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)
                """;
        try(Connection connection=DatabaseConnection.getConnection();
            PreparedStatement statement=connection.prepareStatement(sql, java.sql.Statement.RETURN_GENERATED_KEYS)){
            statement.setString(1,itemCode);statement.setString(2,itemName);
            setNullableString(statement,3,productTypeName);setNullableString(statement,4,specification);
            statement.setString(5,purchaseUnitCode);statement.setBigDecimal(6,referenceUnitPrice);
            statement.setString(7,currencyCode);setNullableLong(statement,8,defaultSupplierId);
            setNullableString(statement,9,remark);setNullableLong(statement,10,productTypeId);
            setNullableLong(statement,11,categoryOneId);setNullableLong(statement,12,categoryTwoId);
            setNullableLong(statement,13,categoryThreeId);setNullableLong(statement,14,purchaseUnitId);
            setNullableLong(statement,15,conversionUnitId);statement.executeUpdate();
            try(ResultSet keys=statement.getGeneratedKeys()){if(!keys.next())throw new SQLException("無法取得新品項 ID");return keys.getLong(1);}
        }
    }

    public void updateWithReferences(
            long itemId, String itemName, String productTypeName,
            String specification, String purchaseUnitCode,
            java.math.BigDecimal referenceUnitPrice, String currencyCode,
            Long defaultSupplierId, String remark, Long productTypeId,
            Long categoryOneId, Long categoryTwoId, Long categoryThreeId,
            Long purchaseUnitId, Long conversionUnitId
    ) throws SQLException {
        String sql="""
                UPDATE catalog_items SET item_name=?,category=?,specification=?,unit=?,
                    reference_unit_price=?,currency_code=?,default_supplier_id=?,remark=?,
                    product_type_id=?,category_level_one_id=?,category_level_two_id=?,
                    category_level_three_id=?,purchase_unit_id=?,conversion_unit_id=?
                WHERE id=?
                """;
        try(Connection connection=DatabaseConnection.getConnection();PreparedStatement statement=connection.prepareStatement(sql)){
            statement.setString(1,itemName);setNullableString(statement,2,productTypeName);
            setNullableString(statement,3,specification);statement.setString(4,purchaseUnitCode);
            statement.setBigDecimal(5,referenceUnitPrice);statement.setString(6,currencyCode);
            setNullableLong(statement,7,defaultSupplierId);setNullableString(statement,8,remark);
            setNullableLong(statement,9,productTypeId);setNullableLong(statement,10,categoryOneId);
            setNullableLong(statement,11,categoryTwoId);setNullableLong(statement,12,categoryThreeId);
            setNullableLong(statement,13,purchaseUnitId);setNullableLong(statement,14,conversionUnitId);
            statement.setLong(15,itemId);if(statement.executeUpdate()!=1)throw new SQLException("找不到要修改的品項");
        }
    }

    public void update(
            long itemId,
            String itemName,
            String category,
            String specification,
            String unit,
            java.math.BigDecimal referenceUnitPrice,
            String currencyCode,
            Long defaultSupplierId,
            String remark
    ) throws SQLException {
        String sql = """
                UPDATE catalog_items
                SET item_name = ?,
                    category = ?,
                    specification = ?,
                    unit = ?,
                    reference_unit_price = ?,
                    currency_code = ?,
                    default_supplier_id = ?,
                    remark = ?
                WHERE id = ?
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, itemName);
            setNullableString(statement, 2, category);
            setNullableString(statement, 3, specification);
            statement.setString(4, unit);
            statement.setBigDecimal(5, referenceUnitPrice);
            statement.setString(6, currencyCode);
            setNullableLong(statement, 7, defaultSupplierId);
            setNullableString(statement, 8, remark);
            statement.setLong(9, itemId);

            if (statement.executeUpdate() != 1) {
                throw new SQLException("找不到要修改的品項");
            }
        }
    }

    public void updateActiveStatus(long itemId, boolean active)
            throws SQLException {
        String sql = """
                UPDATE catalog_items
                SET active = ?
                WHERE id = ?
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setBoolean(1, active);
            statement.setLong(2, itemId);

            if (statement.executeUpdate() != 1) {
                throw new SQLException("找不到要更新的品項");
            }
        }
    }

    public Optional<CatalogItem> findById(long itemId)
            throws SQLException {
        String sql = """
                SELECT
                    item.id,
                    item.item_code,
                    item.item_name,
                    item.category,
                    item.specification,
                    item.unit,
                    item.reference_unit_price,
                    item.currency_code,
                    item.product_type_id,
                    item.category_level_one_id,
                    item.category_level_two_id,
                    item.category_level_three_id,
                    item.purchase_unit_id,
                    item.conversion_unit_id,
                    product_type.type_code AS product_type_code,
                    product_type.type_name AS product_type_name,
                    CONCAT_WS(' / ',
                        CONCAT(category_one.category_code, ' - ', category_one.category_name),
                        CONCAT(category_two.category_code, ' - ', category_two.category_name),
                        CONCAT(category_three.category_code, ' - ', category_three.category_name)
                    ) AS category_path,
                    CASE WHEN category_one.id IS NULL THEN NULL
                         WHEN category_one.category_name LIKE '待補名稱%'
                         THEN CONCAT(category_one.category_code, ' - ⚠ 無對照')
                         ELSE CONCAT(category_one.category_code, ' - ', category_one.category_name)
                    END AS category_one_display,
                    CASE WHEN category_two.id IS NULL THEN '— 未細分'
                         WHEN category_two.category_name LIKE '待補名稱%'
                         THEN CONCAT(category_two.category_code, ' - ⚠ 無對照')
                         ELSE CONCAT(category_two.category_code, ' - ', category_two.category_name)
                    END AS category_two_display,
                    CASE WHEN category_three.id IS NULL THEN NULL
                         WHEN category_three.category_name LIKE '待補名稱%'
                         THEN CONCAT(category_three.category_code, ' - ⚠ 無對照')
                         ELSE CONCAT(category_three.category_code, ' - ', category_three.category_name)
                    END AS category_three_display,
                    purchase_unit.unit_name AS purchase_unit_name,
                    CONCAT(conversion_unit.unit_code, ' - ', conversion_unit.unit_name)
                        AS conversion_unit_display,
                    item.default_supplier_id,
                    supplier.supplier_code AS default_supplier_code,
                    supplier.supplier_name AS default_supplier_name,
                    item.remark,
                    item.active,
                    item.created_at,
                    item.updated_at
                FROM catalog_items item
                LEFT JOIN suppliers supplier
                    ON supplier.id = item.default_supplier_id
                LEFT JOIN product_types product_type ON product_type.id = item.product_type_id
                LEFT JOIN product_categories category_one ON category_one.id = item.category_level_one_id
                LEFT JOIN product_categories category_two ON category_two.id = item.category_level_two_id
                LEFT JOIN product_categories category_three ON category_three.id = item.category_level_three_id
                LEFT JOIN measurement_units purchase_unit ON purchase_unit.id = item.purchase_unit_id
                LEFT JOIN measurement_units conversion_unit ON conversion_unit.id = item.conversion_unit_id
                WHERE item.id = ?
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setLong(1, itemId);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (!resultSet.next()) {
                    return Optional.empty();
                }

                return Optional.of(mapCatalogItem(resultSet));
            }
        }
    }

    private CatalogItem mapCatalogItem(ResultSet resultSet)
            throws SQLException {
        Long supplierId = resultSet.getObject(
                "default_supplier_id",
                Long.class
        );

        return new CatalogItem(
                resultSet.getLong("id"),
                resultSet.getString("item_code"),
                resultSet.getString("item_name"),
                resultSet.getString("category"),
                resultSet.getString("specification"),
                resultSet.getString("unit"),
                resultSet.getBigDecimal("reference_unit_price"),
                resultSet.getString("currency_code"),
                resultSet.getObject("product_type_id", Long.class),
                resultSet.getString("product_type_code"),
                resultSet.getString("product_type_name"),
                resultSet.getString("category_path"),
                resultSet.getString("category_one_display"),
                resultSet.getString("category_two_display"),
                resultSet.getString("category_three_display"),
                resultSet.getObject("category_level_one_id", Long.class),
                resultSet.getObject("category_level_two_id", Long.class),
                resultSet.getObject("category_level_three_id", Long.class),
                resultSet.getObject("purchase_unit_id", Long.class),
                resultSet.getObject("conversion_unit_id", Long.class),
                resultSet.getString("purchase_unit_name"),
                resultSet.getString("conversion_unit_display"),
                supplierId,
                resultSet.getString("default_supplier_code"),
                resultSet.getString("default_supplier_name"),
                resultSet.getString("remark"),
                resultSet.getBoolean("active"),
                resultSet.getTimestamp("created_at").toLocalDateTime(),
                resultSet.getTimestamp("updated_at").toLocalDateTime()
        );
    }

    private void setItemParameters(
            PreparedStatement statement,
            String itemCode,
            String itemName,
            String category,
            String specification,
            String unit,
            java.math.BigDecimal referenceUnitPrice,
            String currencyCode,
            Long defaultSupplierId,
            String remark
    ) throws SQLException {
        statement.setString(1, itemCode);
        statement.setString(2, itemName);
        setNullableString(statement, 3, category);
        setNullableString(statement, 4, specification);
        statement.setString(5, unit);
        statement.setBigDecimal(6, referenceUnitPrice);
        statement.setString(7, currencyCode);
        setNullableLong(statement, 8, defaultSupplierId);
        setNullableString(statement, 9, remark);
    }

    private void setNullableString(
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

    private void setNullableLong(
            PreparedStatement statement,
            int index,
            Long value
    ) throws SQLException {
        if (value == null) {
            statement.setNull(index, java.sql.Types.BIGINT);
        } else {
            statement.setLong(index, value);
        }
    }
}
