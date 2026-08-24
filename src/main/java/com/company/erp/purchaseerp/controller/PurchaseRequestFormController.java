package com.company.erp.purchaseerp.controller;

import com.company.erp.purchaseerp.model.CreatedPurchaseRequest;
import com.company.erp.purchaseerp.model.CatalogItem;
import com.company.erp.purchaseerp.model.PurchaseRequestItemDraft;
import com.company.erp.purchaseerp.model.User;
import com.company.erp.purchaseerp.model.PurchaseRequest;
import com.company.erp.purchaseerp.model.PurchaseRequestItem;
import com.company.erp.purchaseerp.repository.PurchaseRequestRepository;
import com.company.erp.purchaseerp.service.PurchaseRequestService;
import com.company.erp.purchaseerp.service.PurchaseRequestValidationException;
import com.company.erp.purchaseerp.repository.CatalogItemRepository;
import com.company.erp.purchaseerp.session.UserSession;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DateCell;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.Button;
import javafx.stage.Stage;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.SQLException;
import java.time.LocalDate;

public class PurchaseRequestFormController {

    @FXML private Label pageTitleLabel;
    @FXML private Button saveButton;

    @FXML
    private Label requesterLabel;

    @FXML
    private Label departmentLabel;

    @FXML
    private Label requestDateLabel;

    @FXML
    private DatePicker neededByDatePicker;

    @FXML
    private TextArea purposeArea;

    @FXML
    private TextArea requestRemarkArea;

    @FXML
    private ComboBox<String> currencyComboBox;

    @FXML
    private TextField catalogSearchField;

    @FXML
    private TableView<CatalogItem> catalogItemTable;

    @FXML
    private TableColumn<CatalogItem, String> catalogCodeColumn;

    @FXML
    private TableColumn<CatalogItem, String> catalogNameColumn;

    @FXML
    private TableColumn<CatalogItem, String> catalogCategoryColumn;

    @FXML
    private TableColumn<CatalogItem, String> catalogSpecificationColumn;

    @FXML
    private TableColumn<CatalogItem, String> catalogUnitColumn;

    @FXML
    private TableColumn<CatalogItem, String> catalogPriceColumn;

    @FXML
    private TableColumn<CatalogItem, String> catalogSupplierColumn;

    @FXML
    private Label catalogResultLabel;

    @FXML
    private TextField selectedItemCodeField;

    @FXML
    private TextField itemNameField;

    @FXML
    private TextField specificationField;

    @FXML
    private TextField quantityField;

    @FXML
    private TextField unitField;

    @FXML
    private TextField unitPriceField;

    @FXML
    private TextField supplierField;

    @FXML
    private TextField itemRemarkField;

    @FXML
    private TableView<PurchaseRequestItemDraft> itemTable;

    @FXML
    private TableColumn<PurchaseRequestItemDraft, Number> lineColumn;

    @FXML
    private TableColumn<PurchaseRequestItemDraft, String> itemCodeColumn;

    @FXML
    private TableColumn<PurchaseRequestItemDraft, String> itemNameColumn;

    @FXML
    private TableColumn<PurchaseRequestItemDraft, String> specificationColumn;

    @FXML
    private TableColumn<PurchaseRequestItemDraft, String> quantityColumn;

    @FXML
    private TableColumn<PurchaseRequestItemDraft, String> unitColumn;

    @FXML
    private TableColumn<PurchaseRequestItemDraft, String> unitPriceColumn;

    @FXML
    private TableColumn<PurchaseRequestItemDraft, String> amountColumn;

    @FXML
    private TableColumn<PurchaseRequestItemDraft, String> supplierColumn;

    @FXML
    private Label totalLabel;

    @FXML
    private Label messageLabel;

    private final PurchaseRequestService purchaseRequestService =
            new PurchaseRequestService();

    private final CatalogItemRepository catalogItemRepository =
            new CatalogItemRepository();

    private final ObservableList<PurchaseRequestItemDraft> items =
            FXCollections.observableArrayList();

    private User currentUser;
    private CatalogItem selectedCatalogItem;
    private PurchaseRequest editingRequest;
    private final PurchaseRequestRepository purchaseRequestRepository = new PurchaseRequestRepository();

    @FXML
    private void initialize() {
        currentUser = UserSession.requireCurrentUser();

        requesterLabel.setText(
                currentUser.getDisplayName()
                        + "（" + currentUser.getUsername() + "）"
        );

        departmentLabel.setText(
                currentUser.getDepartmentCode()
                        + " - " + currentUser.getDepartmentName()
        );

        requestDateLabel.setText(LocalDate.now().toString());

        currencyComboBox.getItems().setAll(
                "TWD", "USD", "JPY", "EUR", "CNY"
        );
        currencyComboBox.setValue("TWD");
        currencyComboBox.valueProperty().addListener(
                (observable, oldValue, newValue) -> updateTotal()
        );

        configureNeededByDatePicker();
        configureCatalogTable();
        configureItemTable();
        configureAutoFilledFields();
        searchCatalogItems();
        updateTotal();
    }

    public void editRejected(PurchaseRequest request) {
        if (request.getRequesterId() != currentUser.getId()
                || request.getStatus() != com.company.erp.purchaseerp.model.PurchaseRequestStatus.REJECTED) {
            showError("只有本人被退回的請購單可以修改"); return;
        }
        editingRequest = request;
        pageTitleLabel.setText("修改退回請購單－" + request.getRequestNo());
        saveButton.setText("儲存修改");
        requestDateLabel.setText(request.getRequestDate().toString());
        neededByDatePicker.setValue(request.getNeededByDate());
        purposeArea.setText(request.getPurpose()); requestRemarkArea.setText(request.getRemark());
        currencyComboBox.setValue(request.getCurrencyCode());
        try {
            items.setAll(purchaseRequestRepository.findItems(request.getId()).stream()
                    .map(this::toDraft).toList());
            updateTotal();
        } catch (SQLException exception) { showError("無法載入原請購品項"); exception.printStackTrace(); }
    }

    private PurchaseRequestItemDraft toDraft(PurchaseRequestItem item) {
        return new PurchaseRequestItemDraft(item.getCatalogItemId(), item.getItemCode(), item.getItemName(),
                item.getSpecification(), item.getQuantity(), item.getUnit(), item.getEstimatedUnitPrice(),
                item.getSuggestedSupplier(), item.getRemark());
    }

    private void configureAutoFilledFields() {
        selectedItemCodeField.setEditable(false);
        itemNameField.setEditable(false);
        specificationField.setEditable(false);
        unitField.setEditable(false);
        unitPriceField.setEditable(false);
        supplierField.setEditable(false);
        currencyComboBox.setDisable(true);
    }

    private void configureCatalogTable() {
        catalogCodeColumn.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(data.getValue().getItemCode())
        );

        catalogNameColumn.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(data.getValue().getItemName())
        );

        catalogCategoryColumn.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(
                        nullToEmpty(data.getValue().getCategory())
                )
        );

        catalogSpecificationColumn.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(
                        nullToEmpty(data.getValue().getSpecification())
                )
        );

        catalogUnitColumn.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(data.getValue().getUnit())
        );

        catalogPriceColumn.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(
                        data.getValue().getCurrencyCode()
                                + " "
                                + moneyText(data.getValue()
                                .getReferenceUnitPrice())
                )
        );

        catalogSupplierColumn.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(
                        nullToEmpty(data.getValue()
                                .getDefaultSupplierName())
                )
        );

        catalogItemTable.setOnMouseClicked(event -> {
            if (event.getClickCount() == 2) {
                onSelectCatalogItemButtonClick();
            }
        });
    }

    @FXML
    private void onSearchCatalogItemButtonClick() {
        searchCatalogItems();
    }

    private void searchCatalogItems() {
        try {
            var results = catalogItemRepository.searchActive(
                    catalogSearchField.getText()
            );

            catalogItemTable.getItems().setAll(results);
            catalogResultLabel.setText(
                    "找到 " + results.size() + " 筆啟用品項"
            );

        } catch (SQLException exception) {
            showError("搜尋品項時發生資料庫錯誤");
            exception.printStackTrace();
        }
    }

    @FXML
    private void onSelectCatalogItemButtonClick() {
        CatalogItem item = catalogItemTable
                .getSelectionModel()
                .getSelectedItem();

        if (item == null) {
            showError("請先從搜尋結果選擇品項");
            return;
        }

        if (!items.isEmpty()
                && !currencyComboBox.getValue()
                .equals(item.getCurrencyCode())) {
            showError(
                    "同一張請購單目前只能使用同一幣別；"
                            + "目前為 " + currencyComboBox.getValue()
                            + "，選取品項為 " + item.getCurrencyCode()
            );
            return;
        }

        selectedCatalogItem = item;
        currencyComboBox.setValue(item.getCurrencyCode());
        selectedItemCodeField.setText(item.getItemCode());
        itemNameField.setText(item.getItemName());
        specificationField.setText(
                nullToEmpty(item.getSpecification())
        );
        unitField.setText(item.getUnit());
        unitPriceField.setText(
                moneyText(item.getReferenceUnitPrice())
        );
        supplierField.setText(
                nullToEmpty(item.getDefaultSupplierName())
        );
        quantityField.requestFocus();
        showSuccess("已選擇品項：" + item.getItemCode());
    }

    private void configureNeededByDatePicker() {
        neededByDatePicker.setDayCellFactory(picker ->
                new DateCell() {
                    @Override
                    public void updateItem(
                            LocalDate date,
                            boolean empty
                    ) {
                        super.updateItem(date, empty);
                        setDisable(
                                empty || date.isBefore(LocalDate.now())
                        );
                    }
                }
        );
    }

    private void configureItemTable() {
        itemTable.setItems(items);

        lineColumn.setCellValueFactory(data ->
                new ReadOnlyObjectWrapper<Number>(
                        items.indexOf(data.getValue()) + 1
                )
        );

        itemNameColumn.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(
                        data.getValue().getItemName()
                )
        );

        itemCodeColumn.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(
                        data.getValue().getItemCode()
                )
        );

        specificationColumn.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(
                        nullToEmpty(data.getValue().getSpecification())
                )
        );

        quantityColumn.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(
                        data.getValue().getQuantity().toPlainString()
                )
        );

        unitColumn.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(data.getValue().getUnit())
        );

        unitPriceColumn.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(
                        moneyText(data.getValue().getEstimatedUnitPrice())
                )
        );

        amountColumn.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(
                        moneyText(calculateAmount(data.getValue()))
                )
        );

        supplierColumn.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(
                        nullToEmpty(data.getValue().getSuggestedSupplier())
                )
        );
    }

    @FXML
    private void onAddItemButtonClick() {
        clearMessage();

        try {
            if (selectedCatalogItem == null) {
                throw new IllegalArgumentException(
                        "請先搜尋並選擇品項"
                );
            }

            BigDecimal quantity = parseNumber(
                    quantityField.getText(),
                    "數量"
            );

            BigDecimal unitPrice = parseNumber(
                    unitPriceField.getText(),
                    "預估單價"
            );

            if (quantity.compareTo(BigDecimal.ZERO) <= 0) {
                throw new IllegalArgumentException("數量必須大於 0");
            }

            if (unitPrice.compareTo(BigDecimal.ZERO) < 0) {
                throw new IllegalArgumentException("預估單價不能小於 0");
            }

            boolean duplicated = items.stream()
                    .anyMatch(item ->
                            item.getCatalogItemId().equals(
                                    selectedCatalogItem.getId()
                            )
                    );

            if (duplicated) {
                throw new IllegalArgumentException(
                        "此品項已在請購明細中，請先移除原品項再重新加入"
                );
            }

            items.add(
                    new PurchaseRequestItemDraft(
                            selectedCatalogItem.getId(),
                            selectedCatalogItem.getItemCode(),
                            itemNameField.getText(),
                            specificationField.getText(),
                            quantity,
                            unitField.getText(),
                            unitPrice,
                            supplierField.getText(),
                            itemRemarkField.getText()
                    )
            );

            int addedLineNo = items.size();
            clearItemFields();
            updateTotal();
            showSuccess("第 " + addedLineNo + " 筆品項已加入明細");

        } catch (IllegalArgumentException exception) {
            showError(exception.getMessage());
        }
    }

    @FXML
    private void onRemoveItemButtonClick() {
        PurchaseRequestItemDraft selectedItem =
                itemTable.getSelectionModel().getSelectedItem();

        if (selectedItem == null) {
            showError("請先選擇要移除的品項");
            return;
        }

        items.remove(selectedItem);
        updateTotal();
        clearMessage();
    }

    @FXML
    private void onSaveDraftButtonClick() {
        clearMessage();

        try {
            if (editingRequest != null) {
                purchaseRequestService.updateRejected(editingRequest.getId(), currentUser,
                        neededByDatePicker.getValue(), purposeArea.getText(), requestRemarkArea.getText(),
                        currencyComboBox.getValue(), items);
                Alert updated = new Alert(Alert.AlertType.INFORMATION);
                updated.setTitle("修改完成"); updated.setHeaderText("請購單號：" + editingRequest.getRequestNo());
                updated.setContentText("修改已儲存。請返回「退回待修改」頁面確認後重新送出。");
                updated.showAndWait(); showSuccess("修改已儲存"); return;
            }
            CreatedPurchaseRequest created =
                    purchaseRequestService.createDraft(
                            currentUser,
                            neededByDatePicker.getValue(),
                            purposeArea.getText(),
                            requestRemarkArea.getText(),
                            currencyComboBox.getValue(),
                            items
                    );

            Alert alert = new Alert(Alert.AlertType.INFORMATION);
            alert.setTitle("請購草稿建立完成");
            alert.setHeaderText("請購單號：" + created.requestNo());
            alert.setContentText(
                    "草稿已儲存。下一階段完成送審功能後，才能送交主管審核。"
            );
            alert.showAndWait();

            clearRequestForm();
            showSuccess("草稿已建立：" + created.requestNo());

        } catch (PurchaseRequestValidationException exception) {
            showError(exception.getMessage());

        } catch (SQLException exception) {
            showError("儲存請購草稿時發生資料庫錯誤");
            exception.printStackTrace();
        }
    }

    @FXML
    private void onBackButtonClick() {
        try {
            FXMLLoader loader = new FXMLLoader(
                    PurchaseRequestFormController.class.getResource(
                            "/com/company/erp/purchaseerp/dashboard-view.fxml"
                    )
            );

            Parent mainRoot = loader.load();
            Scene scene = itemTable.getScene();
            scene.setRoot(mainRoot);

            Stage stage = (Stage) scene.getWindow();
            stage.setTitle("請採管理系統");

        } catch (IOException exception) {
            showError("無法返回主畫面");
            exception.printStackTrace();
        }
    }

    private BigDecimal parseNumber(String text, String fieldName) {
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("請輸入" + fieldName);
        }

        try {
            return new BigDecimal(text.trim());
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException(
                    fieldName + "必須是有效數字"
            );
        }
    }

    private BigDecimal calculateAmount(PurchaseRequestItemDraft item) {
        return item.getQuantity()
                .multiply(item.getEstimatedUnitPrice())
                .setScale(2, RoundingMode.HALF_UP);
    }

    private void updateTotal() {
        BigDecimal total = items.stream()
                .map(this::calculateAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        totalLabel.setText(
                "預估總額："
                        + currencyComboBox.getValue()
                        + " "
                        + moneyText(total)
        );
    }

    private String moneyText(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP)
                .toPlainString();
    }

    private String nullToEmpty(String value) {
        return value == null ? "" : value;
    }

    private void clearItemFields() {
        selectedCatalogItem = null;
        selectedItemCodeField.clear();
        itemNameField.clear();
        specificationField.clear();
        quantityField.clear();
        unitField.clear();
        unitPriceField.clear();
        supplierField.clear();
        itemRemarkField.clear();
        itemNameField.requestFocus();
    }

    private void clearRequestForm() {
        neededByDatePicker.setValue(null);
        purposeArea.clear();
        requestRemarkArea.clear();
        currencyComboBox.setValue("TWD");
        items.clear();
        clearItemFields();
        updateTotal();
    }

    private void clearMessage() {
        messageLabel.setText("");
        messageLabel.setStyle("");
    }

    private void showSuccess(String message) {
        messageLabel.setStyle("-fx-text-fill: #15803d;");
        messageLabel.setText(message);
    }

    private void showError(String message) {
        messageLabel.setStyle("-fx-text-fill: #b91c1c;");
        messageLabel.setText(message);
    }
}
