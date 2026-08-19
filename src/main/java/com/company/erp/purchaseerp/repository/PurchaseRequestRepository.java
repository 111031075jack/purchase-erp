package com.company.erp.purchaseerp.repository;

import com.company.erp.purchaseerp.database.DatabaseConnection;
import com.company.erp.purchaseerp.model.CreatedPurchaseRequest;
import com.company.erp.purchaseerp.model.PurchaseRequestItemDraft;
import com.company.erp.purchaseerp.model.User;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class PurchaseRequestRepository {

    private static final DateTimeFormatter REQUEST_NO_MONTH =
            DateTimeFormatter.ofPattern("yyyyMM");

    public CreatedPurchaseRequest createDraft(
            User requester,
            LocalDate requestDate,
            LocalDate neededByDate,
            String purpose,
            String remark,
            String currencyCode,
            List<PurchaseRequestItemDraft> items
    ) throws SQLException {

        String insertRequestSql = """
                INSERT INTO purchase_requests (
                    request_no,
                    requester_id,
                    requester_username,
                    requester_display_name,
                    department_id,
                    department_code,
                    department_name,
                    request_date,
                    needed_by_date,
                    purpose,
                    remark,
                    currency_code,
                    estimated_total,
                    status
                )
                VALUES (
                    NULL,
                    ?, ?, ?,
                    ?, ?, ?,
                    ?, ?, ?, ?, ?,
                    0.00,
                    'DRAFT'
                )
                """;

        String updateRequestNoSql = """
                UPDATE purchase_requests
                SET request_no = ?
                WHERE id = ?
                """;

        String insertItemSql = """
                INSERT INTO purchase_request_items (
                    purchase_request_id,
                    line_no,
                    catalog_item_id,
                    item_code,
                    item_name,
                    specification,
                    quantity,
                    unit,
                    estimated_unit_price,
                    suggested_supplier,
                    remark
                )
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;

        String updateTotalSql = """
                UPDATE purchase_requests
                SET estimated_total = ?
                WHERE id = ?
                """;

        String insertHistorySql = """
                INSERT INTO purchase_request_history (
                    purchase_request_id,
                    action_by_user_id,
                    action_by_username,
                    action_by_display_name,
                    action_code,
                    from_status,
                    to_status,
                    comment
                )
                VALUES (?, ?, ?, ?, 'CREATE_DRAFT', NULL, 'DRAFT', ?)
                """;

        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);

            try {
                long requestId = insertRequest(
                        connection,
                        insertRequestSql,
                        requester,
                        requestDate,
                        neededByDate,
                        purpose,
                        remark,
                        currencyCode
                );

                String requestNo = createRequestNo(
                        requestId,
                        requestDate
                );

                updateRequestNo(
                        connection,
                        updateRequestNoSql,
                        requestId,
                        requestNo
                );

                BigDecimal estimatedTotal = insertItems(
                        connection,
                        insertItemSql,
                        requestId,
                        items
                );

                updateEstimatedTotal(
                        connection,
                        updateTotalSql,
                        requestId,
                        estimatedTotal
                );

                insertCreateHistory(
                        connection,
                        insertHistorySql,
                        requestId,
                        requester
                );

                connection.commit();

                return new CreatedPurchaseRequest(
                        requestId,
                        requestNo
                );

            } catch (SQLException | RuntimeException exception) {
                connection.rollback();
                throw exception;
            }
        }
    }

    private long insertRequest(
            Connection connection,
            String sql,
            User requester,
            LocalDate requestDate,
            LocalDate neededByDate,
            String purpose,
            String remark,
            String currencyCode
    ) throws SQLException {

        try (PreparedStatement statement = connection.prepareStatement(
                sql,
                Statement.RETURN_GENERATED_KEYS
        )) {
            statement.setLong(1, requester.getId());
            statement.setString(2, requester.getUsername());
            statement.setString(3, requester.getDisplayName());
            statement.setLong(4, requester.getDepartmentId());
            statement.setString(5, requester.getDepartmentCode());
            statement.setString(6, requester.getDepartmentName());
            statement.setDate(7, Date.valueOf(requestDate));

            if (neededByDate == null) {
                statement.setNull(8, Types.DATE);
            } else {
                statement.setDate(8, Date.valueOf(neededByDate));
            }

            statement.setString(9, purpose);
            setNullableString(statement, 10, remark);
            statement.setString(11, currencyCode);

            if (statement.executeUpdate() != 1) {
                throw new SQLException("建立請購單主檔失敗");
            }

            try (ResultSet generatedKeys = statement.getGeneratedKeys()) {
                if (!generatedKeys.next()) {
                    throw new SQLException("無法取得新請購單 ID");
                }

                return generatedKeys.getLong(1);
            }
        }
    }

    private void updateRequestNo(
            Connection connection,
            String sql,
            long requestId,
            String requestNo
    ) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, requestNo);
            statement.setLong(2, requestId);

            if (statement.executeUpdate() != 1) {
                throw new SQLException("建立請購單號失敗");
            }
        }
    }

    private BigDecimal insertItems(
            Connection connection,
            String sql,
            long requestId,
            List<PurchaseRequestItemDraft> items
    ) throws SQLException {

        BigDecimal total = BigDecimal.ZERO;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            for (int index = 0; index < items.size(); index++) {
                PurchaseRequestItemDraft item = items.get(index);

                statement.setLong(1, requestId);
                statement.setInt(2, index + 1);
                statement.setLong(3, item.getCatalogItemId());
                statement.setString(4, item.getItemCode());
                statement.setString(5, item.getItemName());
                setNullableString(statement, 6, item.getSpecification());
                statement.setBigDecimal(7, item.getQuantity());
                statement.setString(8, item.getUnit());
                statement.setBigDecimal(9, item.getEstimatedUnitPrice());
                setNullableString(statement, 10, item.getSuggestedSupplier());
                setNullableString(statement, 11, item.getRemark());
                statement.addBatch();

                BigDecimal amount = item.getQuantity()
                        .multiply(item.getEstimatedUnitPrice())
                        .setScale(2, RoundingMode.HALF_UP);

                total = total.add(amount);
            }

            int[] results = statement.executeBatch();

            if (results.length != items.size()) {
                throw new SQLException("請購明細新增筆數不正確");
            }

            for (int result : results) {
                if (result == Statement.EXECUTE_FAILED) {
                    throw new SQLException("部分請購明細新增失敗");
                }
            }
        }

        return total.setScale(2, RoundingMode.HALF_UP);
    }

    private void updateEstimatedTotal(
            Connection connection,
            String sql,
            long requestId,
            BigDecimal estimatedTotal
    ) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setBigDecimal(1, estimatedTotal);
            statement.setLong(2, requestId);

            if (statement.executeUpdate() != 1) {
                throw new SQLException("更新請購預估總額失敗");
            }
        }
    }

    private void insertCreateHistory(
            Connection connection,
            String sql,
            long requestId,
            User requester
    ) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, requestId);
            statement.setLong(2, requester.getId());
            statement.setString(3, requester.getUsername());
            statement.setString(4, requester.getDisplayName());
            statement.setString(5, "建立請購草稿");

            if (statement.executeUpdate() != 1) {
                throw new SQLException("建立請購歷程失敗");
            }
        }
    }

    private String createRequestNo(
            long requestId,
            LocalDate requestDate
    ) {
        return "PR-"
                + REQUEST_NO_MONTH.format(requestDate)
                + "-"
                + String.format("%06d", requestId);
    }

    private void setNullableString(
            PreparedStatement statement,
            int parameterIndex,
            String value
    ) throws SQLException {
        if (value == null || value.isBlank()) {
            statement.setNull(parameterIndex, Types.VARCHAR);
        } else {
            statement.setString(parameterIndex, value);
        }
    }
}
