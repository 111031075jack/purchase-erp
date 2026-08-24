package com.company.erp.purchaseerp.controller;

import com.company.erp.purchaseerp.model.Supplier;
import com.company.erp.purchaseerp.model.User;
import com.company.erp.purchaseerp.repository.SupplierRepository;
import com.company.erp.purchaseerp.service.SupplierManagementException;
import com.company.erp.purchaseerp.service.SupplierService;
import com.company.erp.purchaseerp.session.UserSession;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.stage.Stage;

import java.io.IOException;
import java.sql.SQLException;
import java.util.List;

public class SupplierManagementController {

    @FXML private TextField searchField;
    @FXML private ComboBox<String> statusComboBox;
    @FXML private Label resultLabel;
    @FXML private Label messageLabel;
    @FXML private Tab addTab;
    @FXML private TableView<Supplier> supplierTable;
    @FXML private TableColumn<Supplier, String> codeColumn;
    @FXML private TableColumn<Supplier, String> nameColumn;
    @FXML private TableColumn<Supplier, String> taxIdColumn;
    @FXML private TableColumn<Supplier, String> contactColumn;
    @FXML private TableColumn<Supplier, String> phoneColumn;
    @FXML private TableColumn<Supplier, String> emailColumn;
    @FXML private TableColumn<Supplier, String> activeColumn;
    @FXML private TableColumn<Supplier, Void> actionColumn;

    @FXML private TextField codeField;
    @FXML private TextField nameField;
    @FXML private TextField taxIdField;
    @FXML private TextField contactField;
    @FXML private TextField phoneField;
    @FXML private TextField emailField;
    @FXML private TextArea addressArea;
    @FXML private TextArea remarkArea;

    private final SupplierRepository repository = new SupplierRepository();
    private final SupplierService service = new SupplierService();
    private User currentUser;
    private boolean canManage;

    @FXML
    private void initialize() {
        currentUser = UserSession.requireCurrentUser();
        canManage = currentUser.isAdmin() || currentUser.hasRole("PURCHASER");
        addTab.setDisable(!canManage);
        actionColumn.setVisible(canManage);
        configureTable();

        statusComboBox.getItems().setAll(canManage
                ? List.of("啟用", "停用", "全部")
                : List.of("啟用"));
        statusComboBox.setValue("啟用");
        statusComboBox.valueProperty().addListener(
                (observable, oldValue, newValue) -> loadSuppliers());
        loadSuppliers();
    }

    private void configureTable() {
        codeColumn.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue().getSupplierCode()));
        nameColumn.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue().getSupplierName()));
        taxIdColumn.setCellValueFactory(data -> new ReadOnlyStringWrapper(empty(data.getValue().getTaxId())));
        contactColumn.setCellValueFactory(data -> new ReadOnlyStringWrapper(empty(data.getValue().getContactPerson())));
        phoneColumn.setCellValueFactory(data -> new ReadOnlyStringWrapper(empty(data.getValue().getPhone())));
        emailColumn.setCellValueFactory(data -> new ReadOnlyStringWrapper(empty(data.getValue().getEmail())));
        activeColumn.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue().isActive() ? "啟用" : "停用"));

        actionColumn.setCellFactory(column -> new TableCell<>() {
            private final Button edit = new Button("修改");
            private final Button toggle = new Button();
            private final HBox buttons = new HBox(8, edit, toggle);
            {
                edit.setOnAction(event -> showEditDialog(row()));
                toggle.setOnAction(event -> changeStatus(row()));
            }
            private Supplier row() { return getTableView().getItems().get(getIndex()); }
            @Override protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || getIndex() >= getTableView().getItems().size()) {
                    setGraphic(null); return;
                }
                Supplier supplier = row();
                toggle.setText(supplier.isActive() ? "停用" : "啟用");
                toggle.setStyle(supplier.isActive()
                        ? "-fx-text-fill: #b91c1c;" : "-fx-text-fill: #15803d;");
                setGraphic(buttons);
            }
        });
    }

    @FXML private void onSearchButtonClick() { loadSuppliers(); }
    @FXML private void onClearButtonClick() {
        searchField.clear(); statusComboBox.setValue("啟用"); loadSuppliers();
    }

    private void loadSuppliers() {
        try {
            String status = statusComboBox.getValue();
            List<Supplier> results = repository.search(
                    searchField == null ? "" : searchField.getText(),
                    canManage && !"啟用".equals(status));
            if ("停用".equals(status)) {
                results = results.stream().filter(value -> !value.isActive()).toList();
            }
            supplierTable.getItems().setAll(results);
            resultLabel.setText("顯示 " + results.size() + " 筆供應商");
        } catch (SQLException exception) {
            showError("查詢供應商失敗"); exception.printStackTrace();
        }
    }

    @FXML
    private void onCreateButtonClick() {
        clearMessage();
        try {
            long id = service.create(
                    currentUser, codeField.getText(), nameField.getText(),
                    taxIdField.getText(), contactField.getText(), phoneField.getText(),
                    emailField.getText(), addressArea.getText(), remarkArea.getText());
            clearForm(); loadSuppliers(); showSuccess("供應商新增成功，ID：" + id);
        } catch (SupplierManagementException exception) {
            showError(exception.getMessage());
        } catch (SQLException exception) {
            if (exception.getErrorCode() == 1062) {
                showError("供應商代碼或統一編號已經存在");
            } else {
                showError("新增供應商時發生資料庫錯誤"); exception.printStackTrace();
            }
        }
    }

    private void showEditDialog(Supplier supplier) {
        TextField name = new TextField(supplier.getSupplierName());
        TextField tax = new TextField(empty(supplier.getTaxId()));
        TextField contact = new TextField(empty(supplier.getContactPerson()));
        TextField phone = new TextField(empty(supplier.getPhone()));
        TextField email = new TextField(empty(supplier.getEmail()));
        TextArea address = new TextArea(empty(supplier.getAddress())); address.setPrefRowCount(2);
        TextArea remark = new TextArea(empty(supplier.getRemark())); remark.setPrefRowCount(2);

        GridPane form = new GridPane(); form.setHgap(12); form.setVgap(10); form.setPadding(new Insets(10));
        form.add(new Label("供應商代碼"), 0, 0); form.add(new Label(supplier.getSupplierCode()), 1, 0);
        form.add(new Label("名稱"), 0, 1); form.add(name, 1, 1);
        form.add(new Label("統一編號"), 0, 2); form.add(tax, 1, 2);
        form.add(new Label("聯絡人"), 0, 3); form.add(contact, 1, 3);
        form.add(new Label("電話"), 0, 4); form.add(phone, 1, 4);
        form.add(new Label("Email"), 0, 5); form.add(email, 1, 5);
        form.add(new Label("地址"), 0, 6); form.add(address, 1, 6);
        form.add(new Label("備註"), 0, 7); form.add(remark, 1, 7);

        ButtonType save = new ButtonType("儲存修改", ButtonBar.ButtonData.OK_DONE);
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.initOwner(supplierTable.getScene().getWindow());
        dialog.setTitle("修改供應商"); dialog.setHeaderText(supplier.getSupplierCode());
        dialog.getDialogPane().setContent(form);
        dialog.getDialogPane().getButtonTypes().addAll(save, ButtonType.CANCEL);
        if (dialog.showAndWait().filter(save::equals).isEmpty()) return;

        try {
            service.update(currentUser, supplier, name.getText(), tax.getText(),
                    contact.getText(), phone.getText(), email.getText(),
                    address.getText(), remark.getText());
            loadSuppliers(); showSuccess("供應商修改成功：" + supplier.getSupplierCode());
        } catch (SupplierManagementException exception) {
            showError(exception.getMessage());
        } catch (SQLException exception) {
            if (exception.getErrorCode() == 1062) showError("統一編號已被其他供應商使用");
            else { showError("修改供應商時發生資料庫錯誤"); exception.printStackTrace(); }
        }
    }

    private void changeStatus(Supplier supplier) {
        boolean newStatus = !supplier.isActive();
        String action = newStatus ? "啟用" : "停用";
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("確認" + action + "供應商");
        alert.setHeaderText("確定要" + action + "「" + supplier.getSupplierName() + "」嗎？");
        if (alert.showAndWait().filter(ButtonType.OK::equals).isEmpty()) return;
        try {
            service.changeActiveStatus(currentUser, supplier, newStatus);
            loadSuppliers(); showSuccess("供應商已" + action + "：" + supplier.getSupplierCode());
        } catch (SupplierManagementException exception) {
            showError(exception.getMessage());
        } catch (SQLException exception) {
            showError("更新供應商狀態失敗"); exception.printStackTrace();
        }
    }

    @FXML
    private void onBackButtonClick() {
        try {
            Parent root = new FXMLLoader(getClass().getResource(
                    "/com/company/erp/purchaseerp/dashboard-view.fxml")).load();
            Scene scene = supplierTable.getScene(); scene.setRoot(root);
            ((Stage) scene.getWindow()).setTitle("請採管理系統");
        } catch (IOException exception) {
            showError("無法返回主畫面"); exception.printStackTrace();
        }
    }

    private void clearForm() {
        codeField.clear(); nameField.clear(); taxIdField.clear(); contactField.clear();
        phoneField.clear(); emailField.clear(); addressArea.clear(); remarkArea.clear();
        codeField.requestFocus();
    }
    private String empty(String value) { return value == null ? "" : value; }
    private void clearMessage() { messageLabel.setText(""); messageLabel.setStyle(""); }
    private void showSuccess(String value) { messageLabel.setStyle("-fx-text-fill: #15803d;"); messageLabel.setText(value); }
    private void showError(String value) { messageLabel.setStyle("-fx-text-fill: #b91c1c;"); messageLabel.setText(value); }
}
