package com.company.erp.purchaseerp.repository;

import com.company.erp.purchaseerp.database.DatabaseConnection;
import com.company.erp.purchaseerp.model.CreatedPurchaseRequest;
import com.company.erp.purchaseerp.model.PurchaseRequestItemDraft;
import com.company.erp.purchaseerp.model.User;
import com.company.erp.purchaseerp.model.PurchaseRequest;
import com.company.erp.purchaseerp.model.PurchaseRequestStatus;
import com.company.erp.purchaseerp.model.PurchaseRequestItem;
import com.company.erp.purchaseerp.model.PurchaseRequestHistory;
import com.company.erp.purchaseerp.model.PurchaseProcurement;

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
import java.util.ArrayList;
import java.util.Optional;

public class PurchaseRequestRepository {

    public Optional<PurchaseProcurement> findProcurement(long requestId) throws SQLException {
        String sql="""
                SELECT id,purchase_request_id,purchase_order_no,supplier_name,warehouse_id,warehouse_code,warehouse_name,expected_delivery_date,
                       procurement_note,handled_by_display_name
                FROM purchase_request_procurements WHERE purchase_request_id=?
                """;
        try(Connection c=DatabaseConnection.getConnection();PreparedStatement s=c.prepareStatement(sql)){
            s.setLong(1,requestId);try(ResultSet r=s.executeQuery()){if(!r.next())return Optional.empty();
                Date delivery=r.getDate("expected_delivery_date");
                return Optional.of(new PurchaseProcurement(r.getLong("id"),r.getLong("purchase_request_id"),
                        r.getString("purchase_order_no"),r.getString("supplier_name"),r.getLong("warehouse_id"),
                        r.getString("warehouse_code"),r.getString("warehouse_name"),
                        delivery==null?null:delivery.toLocalDate(),r.getString("procurement_note"),
                        r.getString("handled_by_display_name")));}
        }
    }

    public void saveProcurement(long requestId,User user,String orderNo,String supplier,com.company.erp.purchaseerp.model.Warehouse warehouse,
                                LocalDate expectedDate,String note)throws SQLException{
        if(!user.isAdmin()&&!user.hasRole("PURCHASER"))throw new IllegalStateException("你沒有維護採購資料的權限");
        String normalizedNo=required(orderNo,"請輸入採購單號",50);
        String normalizedSupplier=required(supplier,"請輸入實際供應商",200);
        if(warehouse==null||!warehouse.isActive())throw new IllegalArgumentException("請選擇啟用中的到貨倉庫");
        String normalizedNote=note==null||note.isBlank()?null:note.trim();
        if(normalizedNote!=null&&normalizedNote.length()>1000)throw new IllegalArgumentException("採購備註不可超過 1000 個字元");
        String sql="""
                INSERT INTO purchase_request_procurements(purchase_request_id,purchase_order_no,supplier_name,warehouse_id,warehouse_code,warehouse_name,
                    expected_delivery_date,procurement_note,handled_by_user_id,handled_by_username,handled_by_display_name)
                SELECT id,?,?,?,?,?,?,?,?,?,? FROM purchase_requests WHERE id=? AND status='PURCHASING'
                ON DUPLICATE KEY UPDATE purchase_order_no=VALUES(purchase_order_no),supplier_name=VALUES(supplier_name),
                    warehouse_id=VALUES(warehouse_id),warehouse_code=VALUES(warehouse_code),warehouse_name=VALUES(warehouse_name),
                    expected_delivery_date=VALUES(expected_delivery_date),procurement_note=VALUES(procurement_note),
                    handled_by_user_id=VALUES(handled_by_user_id),handled_by_username=VALUES(handled_by_username),
                    handled_by_display_name=VALUES(handled_by_display_name)
                """;
        try(Connection c=DatabaseConnection.getConnection();PreparedStatement s=c.prepareStatement(sql)){
            s.setString(1,normalizedNo);s.setString(2,normalizedSupplier);s.setLong(3,warehouse.getId());s.setString(4,warehouse.getCode());s.setString(5,warehouse.getName());
            if(expectedDate==null)s.setNull(6,Types.DATE);else s.setDate(6,Date.valueOf(expectedDate));
            setNullableString(s,7,normalizedNote);s.setLong(8,user.getId());s.setString(9,user.getUsername());
            s.setString(10,user.getDisplayName());s.setLong(11,requestId);
            if(s.executeUpdate()<1)throw new IllegalStateException("只有採購處理中的請購單可以登錄採購資料");
        }
    }

    public void completePurchasing(long requestId,User user)throws SQLException{
        if(!user.isAdmin()&&!user.hasRole("PURCHASER"))throw new IllegalStateException("你沒有完成採購的權限");
        String update="""
                UPDATE purchase_requests pr SET pr.status='RECEIVING',pr.version_no=pr.version_no+1
                WHERE pr.id=? AND pr.status='PURCHASING'
                  AND EXISTS(SELECT 1 FROM purchase_request_procurements p WHERE p.purchase_request_id=pr.id AND p.warehouse_id IS NOT NULL)
                """;
        String history="""
                INSERT INTO purchase_request_history(purchase_request_id,action_by_user_id,action_by_username,
                    action_by_display_name,action_code,from_status,to_status,comment)
                VALUES(?,?,?,?,'SEND_RECEIVING','PURCHASING','RECEIVING','採購完成，送交驗收入庫')
                """;
        try(Connection c=DatabaseConnection.getConnection()){c.setAutoCommit(false);try{
            try(PreparedStatement s=c.prepareStatement(update)){s.setLong(1,requestId);if(s.executeUpdate()!=1)throw new IllegalStateException("請先完整登錄採購資料與到貨倉庫，或單據已被處理");}
            try(PreparedStatement s=c.prepareStatement(history)){s.setLong(1,requestId);s.setLong(2,user.getId());s.setString(3,user.getUsername());s.setString(4,user.getDisplayName());s.executeUpdate();}
            c.commit();
        }catch(SQLException|RuntimeException e){c.rollback();throw e;}}
    }

    private String required(String value,String message,int maxLength){
        String normalized=value==null?"":value.trim();if(normalized.isEmpty())throw new IllegalArgumentException(message);
        if(normalized.length()>maxLength)throw new IllegalArgumentException("內容不可超過 "+maxLength+" 個字元");return normalized;
    }

    public void startPurchasing(long requestId, User purchaser) throws SQLException {
        if (!purchaser.isAdmin() && !purchaser.hasRole("PURCHASER")) {
            throw new IllegalStateException("你沒有開始採購處理的權限");
        }
        String updateSql = """
                UPDATE purchase_requests
                SET status = 'PURCHASING', version_no = version_no + 1
                WHERE id = ? AND status = 'APPROVED'
                """;
        String historySql = """
                INSERT INTO purchase_request_history (
                    purchase_request_id, action_by_user_id, action_by_username,
                    action_by_display_name, action_code, from_status, to_status, comment
                ) VALUES (?, ?, ?, ?, 'START_PURCHASING', 'APPROVED', 'PURCHASING', '採購人員開始處理')
                """;
        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                try (PreparedStatement statement = connection.prepareStatement(updateSql)) {
                    statement.setLong(1, requestId);
                    if (statement.executeUpdate() != 1) {
                        throw new IllegalStateException("無法開始採購：請購單可能已被其他人處理");
                    }
                }
                try (PreparedStatement statement = connection.prepareStatement(historySql)) {
                    statement.setLong(1, requestId);
                    statement.setLong(2, purchaser.getId());
                    statement.setString(3, purchaser.getUsername());
                    statement.setString(4, purchaser.getDisplayName());
                    if (statement.executeUpdate() != 1) throw new SQLException("無法建立開始採購歷程");
                }
                connection.commit();
            } catch (SQLException | RuntimeException exception) {
                connection.rollback();
                throw exception;
            }
        }
    }

    public List<PurchaseRequestHistory> findHistory(long requestId) throws SQLException {
        String sql = """
                SELECT id, action_by_display_name, action_code, from_status,
                       to_status, comment, action_at
                FROM purchase_request_history
                WHERE purchase_request_id = ?
                ORDER BY action_at DESC, id DESC
                """;
        List<PurchaseRequestHistory> history = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, requestId);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    history.add(new PurchaseRequestHistory(
                            resultSet.getLong("id"), resultSet.getString("action_by_display_name"),
                            resultSet.getString("action_code"), resultSet.getString("from_status"),
                            resultSet.getString("to_status"), resultSet.getString("comment"),
                            resultSet.getTimestamp("action_at").toLocalDateTime()
                    ));
                }
            }
        }
        return history;
    }

    public void approve(long requestId, User reviewer) throws SQLException {
        review(requestId, reviewer, true, "審核通過");
    }

    public void reject(long requestId, User reviewer, String reason) throws SQLException {
        String normalized = reason == null ? "" : reason.trim();
        if (normalized.isEmpty()) throw new IllegalArgumentException("退回時必須填寫原因");
        if (normalized.length() > 1000) throw new IllegalArgumentException("退回原因不可超過 1000 個字元");
        review(requestId, reviewer, false, normalized);
    }

    private void review(long requestId, User reviewer, boolean approved, String comment) throws SQLException {
        if (!reviewer.isAdmin() && !reviewer.hasRole("APPROVER")) {
            throw new IllegalStateException("你沒有審核請購單的權限");
        }
        String targetStatus = approved ? "APPROVED" : "REJECTED";
        String actionCode = approved ? "APPROVE" : "REJECT";
        String updateSql = approved ? """
                UPDATE purchase_requests
                SET status = 'APPROVED', approved_at = CURRENT_TIMESTAMP,
                    version_no = version_no + 1
                WHERE id = ? AND status = 'SUBMITTED'
                  AND (? = TRUE OR (requester_id <> ? AND requester_username <> ?))
                """ : """
                UPDATE purchase_requests
                SET status = 'REJECTED', version_no = version_no + 1
                WHERE id = ? AND status = 'SUBMITTED'
                  AND (? = TRUE OR (requester_id <> ? AND requester_username <> ?))
                """;
        String historySql = """
                INSERT INTO purchase_request_history (
                    purchase_request_id, action_by_user_id, action_by_username,
                    action_by_display_name, action_code, from_status, to_status, comment
                ) VALUES (?, ?, ?, ?, ?, 'SUBMITTED', ?, ?)
                """;
        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                try (PreparedStatement statement = connection.prepareStatement(updateSql)) {
                    statement.setLong(1, requestId);
                    statement.setBoolean(2, reviewer.isAdmin());
                    statement.setLong(3, reviewer.getId());
                    statement.setString(4, reviewer.getUsername());
                    if (statement.executeUpdate() != 1) {
                        throw new IllegalStateException("無法審核：請購單可能已被處理；一般審核者也不能審核自己建立的請購單");
                    }
                }
                try (PreparedStatement statement = connection.prepareStatement(historySql)) {
                    statement.setLong(1, requestId); statement.setLong(2, reviewer.getId());
                    statement.setString(3, reviewer.getUsername()); statement.setString(4, reviewer.getDisplayName());
                    statement.setString(5, actionCode); statement.setString(6, targetStatus); statement.setString(7, comment);
                    if (statement.executeUpdate() != 1) throw new SQLException("無法建立審核歷程");
                }
                connection.commit();
            } catch (SQLException | RuntimeException exception) {
                connection.rollback(); throw exception;
            }
        }
    }

    public List<PurchaseRequestItem> findItems(long requestId) throws SQLException {
        String sql = """
                SELECT id, catalog_item_id, line_no, item_code, item_name, specification, quantity, unit,
                       estimated_unit_price, estimated_amount, suggested_supplier, remark
                FROM purchase_request_items
                WHERE purchase_request_id = ?
                ORDER BY line_no
                """;
        List<PurchaseRequestItem> items = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, requestId);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    items.add(new PurchaseRequestItem(
                            resultSet.getLong("id"), resultSet.getObject("catalog_item_id", Long.class), resultSet.getInt("line_no"),
                            resultSet.getString("item_code"), resultSet.getString("item_name"),
                            resultSet.getString("specification"), resultSet.getBigDecimal("quantity"),
                            resultSet.getString("unit"), resultSet.getBigDecimal("estimated_unit_price"),
                            resultSet.getBigDecimal("estimated_amount"), resultSet.getString("suggested_supplier"),
                            resultSet.getString("remark")
                    ));
                }
            }
        }
        return items;
    }

    public void cancelDraft(long requestId, User requester) throws SQLException {
        String updateSql = """
                UPDATE purchase_requests
                SET status = 'CANCELLED', cancelled_at = CURRENT_TIMESTAMP,
                    version_no = version_no + 1
                WHERE id = ? AND requester_id = ? AND status = 'DRAFT'
                """;
        String historySql = """
                INSERT INTO purchase_request_history (
                    purchase_request_id, action_by_user_id, action_by_username,
                    action_by_display_name, action_code, from_status, to_status, comment
                ) VALUES (?, ?, ?, ?, 'CANCEL', 'DRAFT', 'CANCELLED', '申請人作廢草稿')
                """;
        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                try (PreparedStatement statement = connection.prepareStatement(updateSql)) {
                    statement.setLong(1, requestId); statement.setLong(2, requester.getId());
                    if (statement.executeUpdate() != 1) {
                        throw new IllegalStateException("只有本人尚未送出的草稿可以作廢");
                    }
                }
                try (PreparedStatement statement = connection.prepareStatement(historySql)) {
                    statement.setLong(1, requestId); statement.setLong(2, requester.getId());
                    statement.setString(3, requester.getUsername());
                    statement.setString(4, requester.getDisplayName());
                    if (statement.executeUpdate() != 1) throw new SQLException("無法建立作廢歷程");
                }
                connection.commit();
            } catch (SQLException | RuntimeException exception) {
                connection.rollback(); throw exception;
            }
        }
    }

    public void updateRejected(long requestId, User requester, LocalDate neededByDate,
                               String purpose, String remark, String currencyCode,
                               List<PurchaseRequestItemDraft> items) throws SQLException {
        String updateSql="""
                UPDATE purchase_requests SET needed_by_date=?, purpose=?, remark=?, currency_code=?,
                    estimated_total=?, version_no=version_no+1
                WHERE id=? AND requester_id=? AND status='REJECTED'
                """;
        String deleteSql="DELETE FROM purchase_request_items WHERE purchase_request_id=?";
        String insertSql="""
                INSERT INTO purchase_request_items(purchase_request_id,line_no,catalog_item_id,item_code,item_name,
                    specification,quantity,unit,estimated_unit_price,suggested_supplier,remark)
                VALUES(?,?,?,?,?,?,?,?,?,?,?)
                """;
        String historySql="""
                INSERT INTO purchase_request_history(purchase_request_id,action_by_user_id,action_by_username,
                    action_by_display_name,action_code,from_status,to_status,comment)
                VALUES(?,?,?,?,'UPDATE_DRAFT','REJECTED','REJECTED','修改退回的請購單')
                """;
        BigDecimal total=items.stream().map(i->i.getQuantity().multiply(i.getEstimatedUnitPrice()))
                .reduce(BigDecimal.ZERO,BigDecimal::add).setScale(2,RoundingMode.HALF_UP);
        try(Connection c=DatabaseConnection.getConnection()){c.setAutoCommit(false);try{
            try(PreparedStatement s=c.prepareStatement(updateSql)){
                if(neededByDate==null)s.setNull(1,Types.DATE);else s.setDate(1,Date.valueOf(neededByDate));
                s.setString(2,purpose);setNullableString(s,3,remark);s.setString(4,currencyCode);s.setBigDecimal(5,total);
                s.setLong(6,requestId);s.setLong(7,requester.getId());
                if(s.executeUpdate()!=1)throw new IllegalStateException("只有本人被退回的請購單可以修改");
            }
            try(PreparedStatement s=c.prepareStatement(deleteSql)){s.setLong(1,requestId);s.executeUpdate();}
            insertItems(c,insertSql,requestId,items);
            try(PreparedStatement s=c.prepareStatement(historySql)){s.setLong(1,requestId);s.setLong(2,requester.getId());s.setString(3,requester.getUsername());s.setString(4,requester.getDisplayName());s.executeUpdate();}
            c.commit();
        }catch(SQLException|RuntimeException e){c.rollback();throw e;}}
    }

    public void resubmitRejected(long requestId,User requester)throws SQLException{
        transitionRejected(requestId,requester,"SUBMITTED","RESUBMIT","修改完成後重新送出");
    }

    public void cancelRejected(long requestId,User requester)throws SQLException{
        transitionRejected(requestId,requester,"CANCELLED","CANCEL","作廢退回的請購單");
    }

    private void transitionRejected(long requestId,User user,String target,String action,String comment)throws SQLException{
        String timeColumn="SUBMITTED".equals(target)?", submitted_at=CURRENT_TIMESTAMP":", cancelled_at=CURRENT_TIMESTAMP";
        String update="UPDATE purchase_requests SET status=?,version_no=version_no+1"+timeColumn+" WHERE id=? AND requester_id=? AND status='REJECTED'";
        String history="""
                INSERT INTO purchase_request_history(purchase_request_id,action_by_user_id,action_by_username,
                    action_by_display_name,action_code,from_status,to_status,comment) VALUES(?,?,?,?,?,'REJECTED',?,?)
                """;
        try(Connection c=DatabaseConnection.getConnection()){c.setAutoCommit(false);try{
            try(PreparedStatement s=c.prepareStatement(update)){s.setString(1,target);s.setLong(2,requestId);s.setLong(3,user.getId());if(s.executeUpdate()!=1)throw new IllegalStateException("請購單已被更新，請重新整理");}
            try(PreparedStatement s=c.prepareStatement(history)){s.setLong(1,requestId);s.setLong(2,user.getId());s.setString(3,user.getUsername());s.setString(4,user.getDisplayName());s.setString(5,action);s.setString(6,target);s.setString(7,comment);s.executeUpdate();}
            c.commit();
        }catch(SQLException|RuntimeException e){c.rollback();throw e;}}
    }

    public void submitDraft(long requestId, User requester) throws SQLException {
        String updateSql = """
                UPDATE purchase_requests pr
                SET pr.status = 'SUBMITTED',
                    pr.submitted_at = CURRENT_TIMESTAMP,
                    pr.version_no = pr.version_no + 1
                WHERE pr.id = ?
                  AND pr.requester_id = ?
                  AND pr.status = 'DRAFT'
                  AND EXISTS (
                      SELECT 1
                      FROM purchase_request_items pri
                      WHERE pri.purchase_request_id = pr.id
                  )
                """;
        String historySql = """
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
                VALUES (?, ?, ?, ?, 'SUBMIT', 'DRAFT', 'SUBMITTED', '送出請購單進行審核')
                """;

        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                int updated;
                try (PreparedStatement statement = connection.prepareStatement(updateSql)) {
                    statement.setLong(1, requestId);
                    statement.setLong(2, requester.getId());
                    updated = statement.executeUpdate();
                }

                if (updated != 1) {
                    throw new IllegalStateException(
                            "無法送出：請購單不是你的草稿、草稿沒有品項，或已被其他操作更新"
                    );
                }

                try (PreparedStatement statement = connection.prepareStatement(historySql)) {
                    statement.setLong(1, requestId);
                    statement.setLong(2, requester.getId());
                    statement.setString(3, requester.getUsername());
                    statement.setString(4, requester.getDisplayName());
                    if (statement.executeUpdate() != 1) {
                        throw new SQLException("無法建立請購單送出歷程");
                    }
                }

                connection.commit();
            } catch (SQLException | RuntimeException exception) {
                connection.rollback();
                throw exception;
            }
        }
    }

    public List<PurchaseRequest> searchForUser(User user,String keyword,PurchaseRequestStatus status)
            throws SQLException {
        String normalized=keyword==null?"":keyword.trim();String like="%"+normalized+"%";
        String sql="""
                SELECT id,request_no,requester_id,requester_username,requester_display_name,
                       department_id,department_code,department_name,request_date,needed_by_date,
                       purpose,remark,currency_code,estimated_total,status,version_no,
                       submitted_at,approved_at,completed_at,cancelled_at,created_at,updated_at
                FROM purchase_requests
                WHERE (?='' OR status=?)
                  AND (?='' OR request_no LIKE ? OR requester_display_name LIKE ?
                       OR department_name LIKE ? OR purpose LIKE ?)
                ORDER BY created_at DESC,id DESC
                """;
        List<PurchaseRequest> result=new ArrayList<>();
        try(Connection c=DatabaseConnection.getConnection();PreparedStatement s=c.prepareStatement(sql)){
            String statusCode=status==null?"":status.name();
            s.setString(1,statusCode);s.setString(2,statusCode);s.setString(3,normalized);
            for(int i=4;i<=7;i++)s.setString(i,like);
            try(ResultSet r=s.executeQuery()){while(r.next())result.add(mapPurchaseRequest(r));}
        }return result;
    }

    private PurchaseRequest mapPurchaseRequest(ResultSet r)throws SQLException{
        return new PurchaseRequest(r.getLong("id"),r.getString("request_no"),r.getLong("requester_id"),
                r.getString("requester_username"),r.getString("requester_display_name"),r.getLong("department_id"),
                r.getString("department_code"),r.getString("department_name"),r.getDate("request_date").toLocalDate(),
                r.getDate("needed_by_date")==null?null:r.getDate("needed_by_date").toLocalDate(),r.getString("purpose"),
                r.getString("remark"),r.getString("currency_code"),r.getBigDecimal("estimated_total"),
                PurchaseRequestStatus.valueOf(r.getString("status")),r.getInt("version_no"),
                toLocalDateTime(r,"submitted_at"),toLocalDateTime(r,"approved_at"),toLocalDateTime(r,"completed_at"),
                toLocalDateTime(r,"cancelled_at"),r.getTimestamp("created_at").toLocalDateTime(),r.getTimestamp("updated_at").toLocalDateTime());
    }
    private java.time.LocalDateTime toLocalDateTime(ResultSet r,String column)throws SQLException{
        java.sql.Timestamp value=r.getTimestamp(column);return value==null?null:value.toLocalDateTime();
    }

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
