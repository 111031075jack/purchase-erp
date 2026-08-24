package com.company.erp.purchaseerp.controller;

import com.company.erp.purchaseerp.model.*;
import com.company.erp.purchaseerp.repository.PurchaseRequestRepository;
import com.company.erp.purchaseerp.repository.InventoryRepository;
import com.company.erp.purchaseerp.session.UserSession;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.stage.Stage;
import java.io.IOException;
import java.sql.SQLException;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;

public class PurchaseRequestListController {
    @FXML private TextField searchField;
    @FXML private ComboBox<String> statusComboBox;
    @FXML private Label pageTitleLabel, pageDescriptionLabel, resultLabel, messageLabel;
    @FXML private Button clearButton, newRequestButton;
    @FXML private TableView<PurchaseRequest> requestTable;
    @FXML private TableColumn<PurchaseRequest, String> noColumn, requesterColumn, departmentColumn;
    @FXML private TableColumn<PurchaseRequest, String> requestDateColumn, neededDateColumn, purposeColumn;
    @FXML private TableColumn<PurchaseRequest, String> totalColumn, statusColumn, updatedColumn;
    @FXML private TableColumn<PurchaseRequest, Void> actionColumn;
    private final PurchaseRequestRepository repository = new PurchaseRequestRepository();
    private final InventoryRepository inventoryRepository = new InventoryRepository();
    private User currentUser;
    private PurchaseRequestListMode mode = PurchaseRequestListMode.QUERY;
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    @FXML private void initialize() {
        currentUser = UserSession.requireCurrentUser(); configureTable();
        statusComboBox.getItems().add("全部狀態");
        for (PurchaseRequestStatus status : PurchaseRequestStatus.values()) statusComboBox.getItems().add(status.getDisplayName());
        statusComboBox.setValue("全部狀態");
        statusComboBox.valueProperty().addListener((observable, oldValue, newValue) -> loadRequests());
        applyMode(PurchaseRequestListMode.QUERY);
    }

    public void applyMode(PurchaseRequestListMode newMode) {
        mode = newMode == null ? PurchaseRequestListMode.QUERY : newMode;
        pageTitleLabel.setText(mode.getTitle()); pageDescriptionLabel.setText(mode.getDescription());
        PurchaseRequestStatus fixed = mode.getFixedStatus();
        String initialStatus = fixed == null ? "全部狀態" : fixed.getDisplayName();
        statusComboBox.setValue(initialStatus);
        boolean flexibleMode = mode == PurchaseRequestListMode.QUERY
                || mode == PurchaseRequestListMode.MANAGEMENT
                || mode == PurchaseRequestListMode.REVIEW_CENTER;
        statusComboBox.setVisible(flexibleMode); statusComboBox.setManaged(flexibleMode);
        clearButton.setVisible(flexibleMode); clearButton.setManaged(flexibleMode);
        boolean canCreate = (mode == PurchaseRequestListMode.DRAFT || mode == PurchaseRequestListMode.MANAGEMENT)
                && (currentUser.isAdmin() || currentUser.hasRole("REQUESTER"));
        newRequestButton.setVisible(canCreate); newRequestButton.setManaged(canCreate);
        actionColumn.setText("操作"); requestTable.refresh(); loadRequests();
    }

    private void configureTable() {
        noColumn.setCellValueFactory(d -> value(d.getValue().getRequestNo()));
        requesterColumn.setCellValueFactory(d -> value(d.getValue().getRequesterDisplayName()));
        departmentColumn.setCellValueFactory(d -> value(d.getValue().getDepartmentCode() + " - " + d.getValue().getDepartmentName()));
        requestDateColumn.setCellValueFactory(d -> value(DATE.format(d.getValue().getRequestDate())));
        neededDateColumn.setCellValueFactory(d -> value(d.getValue().getNeededByDate() == null ? "—" : DATE.format(d.getValue().getNeededByDate())));
        purposeColumn.setCellValueFactory(d -> value(d.getValue().getPurpose()));
        totalColumn.setCellValueFactory(d -> value(d.getValue().getCurrencyCode() + " " + d.getValue().getEstimatedTotal().toPlainString()));
        statusColumn.setCellValueFactory(d -> value(d.getValue().getStatus().getDisplayName()));
        updatedColumn.setCellValueFactory(d -> value(DATE_TIME.format(d.getValue().getUpdatedAt())));
        configureActionColumn();
    }

    private void configureActionColumn() {
        actionColumn.setCellFactory(column -> new TableCell<>() {
            private final Button detailButton = button("查看明細", "secondary-button");
            private final Button submitButton = button("提交給主管", "primary-button");
            private final Button cancelButton = button("作廢", "secondary-button");
            private final Button approveButton = button("核准", "primary-button");
            private final Button rejectButton = button("退回", "secondary-button");
            private final Button editButton = button("編輯", "secondary-button");
            private final Button resubmitButton = button("重新送出", "primary-button");
            private final Button startPurchasingButton = button("開始採購", "primary-button");
            private final Button procurementButton = button("採購資料", "secondary-button");
            private final Button completeButton = button("送交驗收", "primary-button");
            private final Button stateButton = button("", "secondary-button");
            private final HBox buttons = new HBox(7);
            {
                stateButton.setDisable(true);
                detailButton.setOnAction(event -> showDetail(currentRequest()));
                submitButton.setOnAction(event -> submitDraft(currentRequest()));
                cancelButton.setOnAction(event -> cancelDraft(currentRequest()));
                approveButton.setOnAction(event -> approveRequest(currentRequest()));
                rejectButton.setOnAction(event -> rejectRequest(currentRequest()));
                editButton.setOnAction(event -> editRejected(currentRequest()));
                resubmitButton.setOnAction(event -> resubmitRejected(currentRequest()));
                startPurchasingButton.setOnAction(event -> startPurchasing(currentRequest()));
                procurementButton.setOnAction(event -> editProcurement(currentRequest()));
                completeButton.setOnAction(event -> completePurchasing(currentRequest()));
            }
            private PurchaseRequest currentRequest() { return getTableView().getItems().get(getIndex()); }
            @Override protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || getIndex() >= getTableView().getItems().size()) { setGraphic(null); return; }
                PurchaseRequest request = currentRequest(); buttons.getChildren().setAll(detailButton);
                boolean ownRequest = isOwnRequest(request);
                boolean ownDraft = ownRequest && request.getStatus() == PurchaseRequestStatus.DRAFT;
                if ((mode == PurchaseRequestListMode.DRAFT || mode == PurchaseRequestListMode.MANAGEMENT) && ownDraft) {
                    buttons.getChildren().addAll(submitButton, cancelButton);
                } else if ((mode == PurchaseRequestListMode.APPROVAL || mode == PurchaseRequestListMode.REVIEW_CENTER)
                        && request.getStatus() == PurchaseRequestStatus.SUBMITTED
                        && (currentUser.isAdmin() || !ownRequest)) {
                    buttons.getChildren().addAll(approveButton, rejectButton);
                } else if ((mode == PurchaseRequestListMode.REJECTED || mode == PurchaseRequestListMode.MANAGEMENT)
                        && request.getStatus() == PurchaseRequestStatus.REJECTED
                        && ownRequest) {
                    buttons.getChildren().addAll(editButton, resubmitButton, cancelButton);
                } else if (mode == PurchaseRequestListMode.APPROVED
                        && request.getStatus() == PurchaseRequestStatus.APPROVED
                        && (currentUser.isAdmin() || currentUser.hasRole("PURCHASER"))) {
                    buttons.getChildren().add(startPurchasingButton);
                } else if (mode == PurchaseRequestListMode.PURCHASING
                        && request.getStatus() == PurchaseRequestStatus.PURCHASING
                        && (currentUser.isAdmin() || currentUser.hasRole("PURCHASER"))) {
                    buttons.getChildren().addAll(procurementButton, completeButton);
                }
                else { stateButton.setText(statusActionText(request.getStatus())); buttons.getChildren().add(stateButton); }
                setGraphic(buttons);
            }
        });
    }

    private boolean isOwnRequest(PurchaseRequest request) {
        return request.getRequesterId() == currentUser.getId()
                || request.getRequesterUsername().equalsIgnoreCase(currentUser.getUsername());
    }

    private Button button(String text, String styleClass) { Button button = new Button(text); button.getStyleClass().add(styleClass); return button; }
    private String statusActionText(PurchaseRequestStatus status) {
        return switch (status) {
            case SUBMITTED -> (mode == PurchaseRequestListMode.APPROVAL || mode == PurchaseRequestListMode.REVIEW_CENTER)
                    ? "一般審核者不可審核本人" : "已提交";
            case APPROVED -> "已核准"; case REJECTED -> "已退回"; case PURCHASING -> "處理中";
            case RECEIVING -> "等待驗收入庫"; case COMPLETED -> "已完成"; case CANCELLED -> "已作廢"; case DRAFT -> "草稿";
        };
    }

    private void showDetail(PurchaseRequest request) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/company/erp/purchaseerp/purchase-request-detail-view.fxml"));
            Parent root = loader.load(); ((PurchaseRequestDetailController) loader.getController()).showRequest(request);
            Scene scene = requestTable.getScene(); scene.setRoot(root); ((Stage) scene.getWindow()).setTitle("請採管理系統－請購單明細");
        } catch (IOException e) { showMessage("無法開啟請購單明細", true); e.printStackTrace(); }
    }

    private void submitDraft(PurchaseRequest request) {
        Alert alert = confirmation("提交給主管", "確定提交「" + request.getRequestNo() + "」給主管嗎？", "提交後將等待其他審核人員核准或退回。");
        if (alert.showAndWait().filter(ButtonType.OK::equals).isEmpty()) return;
        try { repository.submitDraft(request.getId(), currentUser); loadRequests(); showMessage("請購單 " + request.getRequestNo() + " 已送出審核", false); }
        catch (IllegalStateException e) { showWarning(e.getMessage()); loadRequests(); }
        catch (SQLException e) { showMessage("提交請購單失敗，請稍後再試", true); e.printStackTrace(); }
    }

    private void cancelDraft(PurchaseRequest request) {
        Alert alert = confirmation("作廢請購草稿", "確定要作廢「" + request.getRequestNo() + "」嗎？", "作廢後不會刪除資料，仍可在查詢頁查看，但不能再送出。");
        if (alert.showAndWait().filter(ButtonType.OK::equals).isEmpty()) return;
        try {
            if (request.getStatus() == PurchaseRequestStatus.REJECTED) repository.cancelRejected(request.getId(), currentUser);
            else repository.cancelDraft(request.getId(), currentUser);
            loadRequests(); showMessage("請購單 " + request.getRequestNo() + " 已作廢", false);
        }
        catch (IllegalStateException e) { showWarning(e.getMessage()); loadRequests(); }
        catch (SQLException e) { showMessage("作廢請購單失敗，請稍後再試", true); e.printStackTrace(); }
    }

    private void approveRequest(PurchaseRequest request) {
        Alert alert = confirmation("核准請購單", "確定核准「" + request.getRequestNo() + "」嗎？",
                "核准後將交由採購人員繼續處理。");
        if (alert.showAndWait().filter(ButtonType.OK::equals).isEmpty()) return;
        try {
            repository.approve(request.getId(), currentUser); loadRequests();
            showMessage("請購單 " + request.getRequestNo() + " 已核准", false);
        } catch (IllegalStateException e) { showWarning(e.getMessage()); loadRequests(); }
        catch (SQLException e) { showMessage("核准請購單失敗，請稍後再試", true); e.printStackTrace(); }
    }

    private void rejectRequest(PurchaseRequest request) {
        TextInputDialog dialog = new TextInputDialog();
        dialog.setTitle("退回請購單"); dialog.setHeaderText("退回「" + request.getRequestNo() + "」");
        dialog.setContentText("退回原因：");
        dialog.showAndWait().ifPresent(reason -> {
            try {
                repository.reject(request.getId(), currentUser, reason); loadRequests();
                showMessage("請購單 " + request.getRequestNo() + " 已退回申請人修改", false);
            } catch (IllegalArgumentException | IllegalStateException e) { showWarning(e.getMessage()); }
            catch (SQLException e) { showMessage("退回請購單失敗，請稍後再試", true); e.printStackTrace(); }
        });
    }

    private void editRejected(PurchaseRequest request) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/company/erp/purchaseerp/purchase-request-form-view.fxml"));
            Parent root = loader.load();
            ((PurchaseRequestFormController) loader.getController()).editRejected(request);
            Scene scene = requestTable.getScene(); scene.setRoot(root);
            ((Stage) scene.getWindow()).setTitle("請採管理系統－修改退回請購單");
        } catch (IOException e) { showMessage("無法開啟修改畫面", true); e.printStackTrace(); }
    }

    private void resubmitRejected(PurchaseRequest request) {
        Alert alert = confirmation("重新送出請購單", "確定重新送出「" + request.getRequestNo() + "」嗎？",
                "請先確認已依照退回原因完成修改。");
        if (alert.showAndWait().filter(ButtonType.OK::equals).isEmpty()) return;
        try { repository.resubmitRejected(request.getId(), currentUser); loadRequests(); showMessage("請購單已重新送出審核", false); }
        catch (IllegalStateException e) { showWarning(e.getMessage()); loadRequests(); }
        catch (SQLException e) { showMessage("重新送出失敗", true); e.printStackTrace(); }
    }

    private void startPurchasing(PurchaseRequest request) {
        Alert alert = confirmation("開始採購", "確定開始處理「" + request.getRequestNo() + "」嗎？",
                "請購單將移至「採購處理中」，並留下操作歷程。");
        if (alert.showAndWait().filter(ButtonType.OK::equals).isEmpty()) return;
        try {
            repository.startPurchasing(request.getId(), currentUser);
            loadRequests();
            showMessage("請購單 " + request.getRequestNo() + " 已進入採購處理", false);
        } catch (IllegalStateException e) {
            showWarning(e.getMessage()); loadRequests();
        } catch (SQLException e) {
            showMessage("開始採購失敗，請稍後再試", true); e.printStackTrace();
        }
    }

    private void editProcurement(PurchaseRequest request) {
        TextField orderNoField=new TextField();TextField supplierField=new TextField();
        ComboBox<Warehouse> warehouseComboBox=new ComboBox<>();warehouseComboBox.setPrefWidth(260);
        warehouseComboBox.setCellFactory(v->warehouseCell());warehouseComboBox.setButtonCell(warehouseCell());
        DatePicker deliveryPicker=new DatePicker();TextArea noteArea=new TextArea();noteArea.setPrefRowCount(3);noteArea.setWrapText(true);
        try{warehouseComboBox.getItems().setAll(inventoryRepository.findWarehouses().stream().filter(Warehouse::isActive).toList());repository.findProcurement(request.getId()).ifPresent(p->{orderNoField.setText(p.getPurchaseOrderNo());
            supplierField.setText(p.getSupplierName());warehouseComboBox.getItems().stream().filter(w->w.getId()==p.getWarehouseId()).findFirst().ifPresent(warehouseComboBox::setValue);deliveryPicker.setValue(p.getExpectedDeliveryDate());noteArea.setText(p.getProcurementNote());});}
        catch(SQLException e){showMessage("無法讀取採購資料，請先確認已執行採購資料表 SQL",true);e.printStackTrace();return;}
        javafx.scene.layout.GridPane form=new javafx.scene.layout.GridPane();form.setHgap(12);form.setVgap(12);
        form.addRow(0,new Label("採購單號"),orderNoField);form.addRow(1,new Label("實際供應商"),supplierField);
        form.addRow(2,new Label("到貨倉庫"),warehouseComboBox);form.addRow(3,new Label("預計到貨日"),deliveryPicker);form.addRow(4,new Label("採購備註"),noteArea);
        Dialog<ButtonType> dialog=new Dialog<>();dialog.setTitle("採購處理資料");dialog.setHeaderText(request.getRequestNo());dialog.getDialogPane().setContent(form);
        ButtonType saveType=new ButtonType("儲存",ButtonBar.ButtonData.OK_DONE);dialog.getDialogPane().getButtonTypes().addAll(saveType,ButtonType.CANCEL);
        if(dialog.showAndWait().filter(saveType::equals).isEmpty())return;
        try{repository.saveProcurement(request.getId(),currentUser,orderNoField.getText(),supplierField.getText(),warehouseComboBox.getValue(),deliveryPicker.getValue(),noteArea.getText());showMessage("採購資料已儲存",false);}
        catch(IllegalArgumentException|IllegalStateException e){showWarning(e.getMessage());}
        catch(SQLException e){showMessage("儲存失敗，請確認已執行採購資料表 SQL",true);e.printStackTrace();}
    }

    private void completePurchasing(PurchaseRequest request) {
        Alert alert=confirmation("送交驗收入庫","確定將「"+request.getRequestNo()+"」送交倉庫驗收嗎？","送交後不會立即增加庫存；必須完成驗收，合格數量才會入庫。");
        if(alert.showAndWait().filter(ButtonType.OK::equals).isEmpty())return;
        try{repository.completePurchasing(request.getId(),currentUser);loadRequests();showMessage("採購資料已送交驗收入庫",false);}
        catch(IllegalStateException e){showWarning(e.getMessage());loadRequests();}
        catch(SQLException e){
            if(e.getMessage()!=null&&e.getMessage().contains("ck_purchase_request_history_"))
                showWarning("資料庫尚未允許新的驗收歷程動作，請重新執行 purchase_receipt_status_migration.sql");
            else showMessage("送交驗收失敗："+e.getMessage(),true);
            e.printStackTrace();
        }
    }

    private Alert confirmation(String title, String header, String content) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION); alert.setTitle(title); alert.setHeaderText(header); alert.setContentText(content); return alert;
    }
    private ListCell<Warehouse> warehouseCell(){return new ListCell<>(){@Override protected void updateItem(Warehouse w,boolean empty){super.updateItem(w,empty);setText(empty||w==null?null:w.getCode()+" - "+w.getName());}};}
    private void showWarning(String message) { Alert alert = new Alert(Alert.AlertType.WARNING); alert.setTitle("無法執行"); alert.setHeaderText(null); alert.setContentText(message); alert.showAndWait(); }
    private void showMessage(String message, boolean error) { messageLabel.setText(message); messageLabel.setStyle(error ? "-fx-text-fill:#b91c1c;" : "-fx-text-fill:#15803d;"); }
    private ReadOnlyStringWrapper value(String text) { return new ReadOnlyStringWrapper(text == null ? "" : text); }
    @FXML private void onSearchClick() { loadRequests(); }
    @FXML private void onClearClick() { searchField.clear(); statusComboBox.setValue("全部狀態"); loadRequests(); }
    private void loadRequests() {
        try {
            List<PurchaseRequest> values = repository.searchForUser(currentUser, searchField.getText(), selectedStatus());
            requestTable.getItems().setAll(values); resultLabel.setText("共 " + values.size() + " 筆請購單"); messageLabel.setText("");
        } catch (SQLException e) { showMessage("無法查詢請購單", true); e.printStackTrace(); }
    }
    private PurchaseRequestStatus selectedStatus() {
        if (mode.getFixedStatus() != null) return mode.getFixedStatus();
        String selected = statusComboBox.getValue(); if (selected == null || "全部狀態".equals(selected)) return null;
        return Arrays.stream(PurchaseRequestStatus.values()).filter(v -> v.getDisplayName().equals(selected)).findFirst().orElse(null);
    }
    @FXML private void onNewRequestClick() { navigate("/com/company/erp/purchaseerp/purchase-request-form-view.fxml", "請採管理系統－新增請購單"); }
    @FXML private void onBackClick() { navigate("/com/company/erp/purchaseerp/dashboard-view.fxml", "請採管理系統"); }
    private void navigate(String resource, String title) {
        try { Parent root = new FXMLLoader(getClass().getResource(resource)).load(); Scene scene = requestTable.getScene(); scene.setRoot(root); ((Stage) scene.getWindow()).setTitle(title); }
        catch (IOException e) { showMessage("無法開啟畫面", true); e.printStackTrace(); }
    }
}
