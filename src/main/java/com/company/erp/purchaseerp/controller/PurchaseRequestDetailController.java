package com.company.erp.purchaseerp.controller;

import com.company.erp.purchaseerp.model.PurchaseRequest;
import com.company.erp.purchaseerp.model.PurchaseRequestItem;
import com.company.erp.purchaseerp.model.PurchaseRequestHistory;
import com.company.erp.purchaseerp.repository.PurchaseRequestRepository;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.io.IOException;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.format.DateTimeFormatter;

public class PurchaseRequestDetailController {
    @FXML private Label requestNoLabel, statusLabel, requesterLabel, departmentLabel;
    @FXML private Label requestDateLabel, neededDateLabel, purposeLabel, remarkLabel, totalLabel, messageLabel;
    @FXML private TableView<PurchaseRequestItem> itemTable;
    @FXML private TableColumn<PurchaseRequestItem, Integer> lineColumn;
    @FXML private TableColumn<PurchaseRequestItem, String> codeColumn, nameColumn, specificationColumn;
    @FXML private TableColumn<PurchaseRequestItem, String> quantityColumn, unitColumn, unitPriceColumn;
    @FXML private TableColumn<PurchaseRequestItem, String> amountColumn, supplierColumn, itemRemarkColumn;
    @FXML private TableView<PurchaseRequestHistory> historyTable;
    @FXML private TableColumn<PurchaseRequestHistory, String> historyTimeColumn, historyActorColumn;
    @FXML private TableColumn<PurchaseRequestHistory, String> historyActionColumn, historyStatusColumn, historyCommentColumn;
    @FXML private VBox procurementBox;
    @FXML private Label orderNoLabel, actualSupplierLabel, receivingWarehouseLabel, expectedDeliveryLabel, procurementNoteLabel, procurementHandlerLabel;
    private final PurchaseRequestRepository repository = new PurchaseRequestRepository();
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    @FXML private void initialize() {
        lineColumn.setCellValueFactory(d -> new ReadOnlyObjectWrapper<>(d.getValue().getLineNo()));
        codeColumn.setCellValueFactory(d -> text(d.getValue().getItemCode()));
        nameColumn.setCellValueFactory(d -> text(d.getValue().getItemName()));
        specificationColumn.setCellValueFactory(d -> text(d.getValue().getSpecification()));
        quantityColumn.setCellValueFactory(d -> text(number(d.getValue().getQuantity())));
        unitColumn.setCellValueFactory(d -> text(d.getValue().getUnit()));
        unitPriceColumn.setCellValueFactory(d -> text(number(d.getValue().getEstimatedUnitPrice())));
        amountColumn.setCellValueFactory(d -> text(number(d.getValue().getEstimatedAmount())));
        supplierColumn.setCellValueFactory(d -> text(d.getValue().getSuggestedSupplier()));
        itemRemarkColumn.setCellValueFactory(d -> text(d.getValue().getRemark()));
        historyTimeColumn.setCellValueFactory(d -> new ReadOnlyStringWrapper(
                d.getValue().getActionAt().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"))));
        historyActorColumn.setCellValueFactory(d -> new ReadOnlyStringWrapper(d.getValue().getActionByDisplayName()));
        historyActionColumn.setCellValueFactory(d -> new ReadOnlyStringWrapper(actionName(d.getValue().getActionCode())));
        historyStatusColumn.setCellValueFactory(d -> new ReadOnlyStringWrapper(
                statusName(d.getValue().getFromStatus()) + " → " + statusName(d.getValue().getToStatus())));
        historyCommentColumn.setCellValueFactory(d -> new ReadOnlyStringWrapper(empty(d.getValue().getComment())));
    }

    public void showRequest(PurchaseRequest request) {
        requestNoLabel.setText(request.getRequestNo());
        statusLabel.setText(request.getStatus().getDisplayName());
        requesterLabel.setText(request.getRequesterDisplayName() + "（" + request.getRequesterUsername() + "）");
        departmentLabel.setText(request.getDepartmentCode() + " - " + request.getDepartmentName());
        requestDateLabel.setText(DATE.format(request.getRequestDate()));
        neededDateLabel.setText(request.getNeededByDate() == null ? "—" : DATE.format(request.getNeededByDate()));
        purposeLabel.setText(empty(request.getPurpose())); remarkLabel.setText(empty(request.getRemark()));
        totalLabel.setText("預估總額：" + request.getCurrencyCode() + " " + number(request.getEstimatedTotal()));
        try {
            itemTable.getItems().setAll(repository.findItems(request.getId()));
            historyTable.getItems().setAll(repository.findHistory(request.getId()));
            repository.findProcurement(request.getId()).ifPresentOrElse(p -> {
                procurementBox.setVisible(true); procurementBox.setManaged(true);
                orderNoLabel.setText(p.getPurchaseOrderNo()); actualSupplierLabel.setText(p.getSupplierName());
                receivingWarehouseLabel.setText(p.getWarehouseCode()+" - "+p.getWarehouseName());
                expectedDeliveryLabel.setText(p.getExpectedDeliveryDate()==null?"—":DATE.format(p.getExpectedDeliveryDate()));
                procurementNoteLabel.setText(empty(p.getProcurementNote())); procurementHandlerLabel.setText(p.getHandledByDisplayName());
            }, () -> { procurementBox.setVisible(false); procurementBox.setManaged(false); });
        }
        catch (SQLException e) { messageLabel.setText("無法讀取請購明細"); e.printStackTrace(); }
    }

    private ReadOnlyStringWrapper text(String value) { return new ReadOnlyStringWrapper(empty(value)); }
    private String empty(String value) { return value == null || value.isBlank() ? "—" : value; }
    private String number(BigDecimal value) { return value == null ? "0" : value.stripTrailingZeros().toPlainString(); }
    private String actionName(String code) {
        if (code == null) return "—";
        return switch (code) {
            case "CREATE_DRAFT" -> "建立草稿"; case "UPDATE_DRAFT" -> "修改草稿";
            case "SUBMIT" -> "送出審核"; case "APPROVE" -> "核准"; case "REJECT" -> "退回";
            case "RESUBMIT" -> "重新送出"; case "START_PURCHASING" -> "開始採購";
            case "SEND_RECEIVING" -> "送交驗收"; case "RECEIVE" -> "驗收入庫";
            case "COMPLETE" -> "完成"; case "CANCEL" -> "作廢"; default -> code;
        };
    }
    private String statusName(String code) {
        if (code == null) return "—";
        try { return com.company.erp.purchaseerp.model.PurchaseRequestStatus.valueOf(code).getDisplayName(); }
        catch (IllegalArgumentException exception) { return code; }
    }

    @FXML private void onBackClick() {
        try {
            Parent root = new FXMLLoader(getClass().getResource("/com/company/erp/purchaseerp/dashboard-view.fxml")).load();
            Scene scene = itemTable.getScene(); scene.setRoot(root);
            ((Stage) scene.getWindow()).setTitle("請採管理系統");
        } catch (IOException e) { messageLabel.setText("無法返回主畫面"); e.printStackTrace(); }
    }
}
