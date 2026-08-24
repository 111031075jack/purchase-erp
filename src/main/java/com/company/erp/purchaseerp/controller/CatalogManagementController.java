package com.company.erp.purchaseerp.controller;

import com.company.erp.purchaseerp.model.CatalogItem;
import com.company.erp.purchaseerp.model.CatalogImportPreview;
import com.company.erp.purchaseerp.model.CatalogImportRow;
import com.company.erp.purchaseerp.model.CatalogImportStatus;
import com.company.erp.purchaseerp.model.Supplier;
import com.company.erp.purchaseerp.model.User;
import com.company.erp.purchaseerp.model.ProductType;
import com.company.erp.purchaseerp.model.ProductCategory;
import com.company.erp.purchaseerp.model.MeasurementUnit;
import com.company.erp.purchaseerp.repository.CatalogItemRepository;
import com.company.erp.purchaseerp.repository.SupplierRepository;
import com.company.erp.purchaseerp.repository.ProductTypeRepository;
import com.company.erp.purchaseerp.repository.ProductCategoryRepository;
import com.company.erp.purchaseerp.repository.MeasurementUnitRepository;
import com.company.erp.purchaseerp.service.CatalogItemManagementException;
import com.company.erp.purchaseerp.service.CatalogItemService;
import com.company.erp.purchaseerp.service.CatalogImportException;
import com.company.erp.purchaseerp.service.CatalogImportService;
import com.company.erp.purchaseerp.session.UserSession;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.stage.Stage;
import javafx.stage.FileChooser;
import javafx.util.StringConverter;

import java.io.IOException;
import java.io.File;
import java.sql.SQLException;
import java.util.List;

public class CatalogManagementController {
    private static final ProductCategory NO_MIDDLE_CATEGORY =
            new ProductCategory(0,"","— 未細分",2,null,null,null,true);

    @FXML private TextField searchField;
    @FXML private ComboBox<String> statusComboBox;
    @FXML private Label resultLabel;
    @FXML private Label messageLabel;
    @FXML private Tab addTab;
    @FXML private Tab importTab;

    @FXML private TableView<CatalogItem> itemTable;
    @FXML private TableColumn<CatalogItem, String> codeColumn;
    @FXML private TableColumn<CatalogItem, String> nameColumn;
    @FXML private TableColumn<CatalogItem, String> categoryColumn;
    @FXML private TableColumn<CatalogItem, String> categoryOneColumn;
    @FXML private TableColumn<CatalogItem, String> categoryTwoColumn;
    @FXML private TableColumn<CatalogItem, String> categoryThreeColumn;
    @FXML private TableColumn<CatalogItem, String> specificationColumn;
    @FXML private TableColumn<CatalogItem, String> unitColumn;
    @FXML private TableColumn<CatalogItem, String> conversionUnitColumn;
    @FXML private TableColumn<CatalogItem, String> priceColumn;
    @FXML private TableColumn<CatalogItem, String> supplierColumn;
    @FXML private TableColumn<CatalogItem, String> activeColumn;
    @FXML private TableColumn<CatalogItem, Void> actionColumn;

    @FXML private TextField itemCodeField;
    @FXML private TextField itemNameField;
    @FXML private ComboBox<ProductType> productTypeComboBox;
    @FXML private ComboBox<ProductCategory> categoryOneComboBox;
    @FXML private ComboBox<ProductCategory> categoryTwoComboBox;
    @FXML private ComboBox<ProductCategory> categoryThreeComboBox;
    @FXML private TextArea specificationArea;
    @FXML private ComboBox<MeasurementUnit> purchaseUnitComboBox;
    @FXML private ComboBox<MeasurementUnit> conversionUnitComboBox;
    @FXML private TextField priceField;
    @FXML private ComboBox<String> currencyComboBox;
    @FXML private ComboBox<Supplier> supplierComboBox;
    @FXML private TextArea remarkArea;

    @FXML private TextField importFileField;
    @FXML private Button chooseImportFileButton;
    @FXML private Button previewImportButton;
    @FXML private Button confirmImportButton;
    @FXML private Label importSummaryLabel;
    @FXML private TableView<CatalogImportRow> importTable;
    @FXML private TableColumn<CatalogImportRow, String> importRowColumn;
    @FXML private TableColumn<CatalogImportRow, String> importCodeColumn;
    @FXML private TableColumn<CatalogImportRow, String> importNameColumn;
    @FXML private TableColumn<CatalogImportRow, String> importCategoryColumn;
    @FXML private TableColumn<CatalogImportRow, String> importSpecificationColumn;
    @FXML private TableColumn<CatalogImportRow, String> importUnitColumn;
    @FXML private TableColumn<CatalogImportRow, String> importPriceColumn;
    @FXML private TableColumn<CatalogImportRow, String> importStatusColumn;
    @FXML private TableColumn<CatalogImportRow, String> importMessageColumn;

    private final CatalogItemRepository catalogItemRepository =
            new CatalogItemRepository();
    private final SupplierRepository supplierRepository =
            new SupplierRepository();
    private final CatalogItemService catalogItemService =
            new CatalogItemService();
    private final CatalogImportService catalogImportService =
            new CatalogImportService();
    private final ProductTypeRepository productTypeRepository = new ProductTypeRepository();
    private final ProductCategoryRepository categoryRepository = new ProductCategoryRepository();
    private final MeasurementUnitRepository unitRepository = new MeasurementUnitRepository();

    private User currentUser;
    private boolean canManage;
    private List<Supplier> activeSuppliers = List.of();
    private File selectedImportFile;
    private CatalogImportPreview currentImportPreview;
    private List<ProductCategory> categoryOptions = List.of();

    @FXML
    private void initialize() {
        currentUser = UserSession.requireCurrentUser();
        canManage = currentUser.isAdmin()
                || currentUser.hasRole("PURCHASER");

        addTab.setDisable(!canManage);
        importTab.setDisable(!canManage);
        actionColumn.setVisible(canManage);

        configureTable();
        configureImportTable();
        configureOptions();
        loadSuppliers();
        loadReferenceOptions();
        loadItems();
    }

    private void loadReferenceOptions() {
        try {
            productTypeComboBox.setConverter(displayConverter(ProductType::getDisplayName));
            categoryOneComboBox.setConverter(displayConverter(ProductCategory::getDisplayName));
            categoryTwoComboBox.setConverter(displayConverter(ProductCategory::getDisplayName));
            categoryThreeComboBox.setConverter(displayConverter(ProductCategory::getDisplayName));
            purchaseUnitComboBox.setConverter(displayConverter(MeasurementUnit::getDisplayName));
            conversionUnitComboBox.setConverter(displayConverter(MeasurementUnit::getDisplayName));
            productTypeComboBox.getItems().setAll(productTypeRepository.findAll().stream().filter(ProductType::isActive).toList());
            categoryOptions=categoryRepository.findAll().stream().filter(ProductCategory::isActive).toList();
            categoryOneComboBox.getItems().setAll(categoryOptions.stream().filter(v->v.getLevel()==1).toList());
            List<MeasurementUnit> activeUnits=unitRepository.findAll().stream().filter(MeasurementUnit::isActive).toList();
            purchaseUnitComboBox.getItems().setAll(activeUnits);conversionUnitComboBox.getItems().setAll(activeUnits);
            categoryOneComboBox.valueProperty().addListener((o,a,b)->{
                categoryTwoComboBox.setValue(null);categoryThreeComboBox.setValue(null);
                loadAllowedCategories(categoryTwoComboBox,b,2);
            });
            categoryTwoComboBox.valueProperty().addListener((o,a,b)->{
                categoryThreeComboBox.setValue(null);
                loadAllowedThirdCategories(categoryThreeComboBox,categoryOneComboBox.getValue(),b);
            });
        } catch(SQLException e){showError("無法載入品項類型、分類或單位主檔");e.printStackTrace();}
    }

    private void loadAllowedCategories(ComboBox<ProductCategory> target,ProductCategory parent,int childLevel){
        if(parent==null){target.getItems().clear();return;}
        try{
            List<ProductCategory> values=new java.util.ArrayList<>(categoryRepository.findAllowedChildren(parent.getId(),childLevel));
            if(childLevel==2&&categoryRepository.hasNoMiddlePath(parent.getId()))values.add(0,NO_MIDDLE_CATEGORY);
            target.getItems().setAll(values);
        }
        catch(SQLException e){target.getItems().clear();showError("無法載入分類組合，請先執行分類去重 SQL");e.printStackTrace();}
    }

    private void loadAllowedThirdCategories(ComboBox<ProductCategory> target,ProductCategory one,ProductCategory two){
        if(one==null||two==null){target.getItems().clear();return;}
        try{target.getItems().setAll(categoryRepository.findAllowedLevelThree(one.getId(),two.getId()==0?null:two.getId()));}
        catch(SQLException e){target.getItems().clear();showError("無法載入小分類組合");e.printStackTrace();}
    }

    private <T> StringConverter<T> displayConverter(java.util.function.Function<T,String> display) {
        return new StringConverter<>() { public String toString(T value){return value==null?"":display.apply(value);} public T fromString(String text){return null;} };
    }

    private void configureImportTable() {
        importRowColumn.setCellValueFactory(data -> new ReadOnlyStringWrapper(
                String.valueOf(data.getValue().getExcelRowNumber())));
        importCodeColumn.setCellValueFactory(data -> new ReadOnlyStringWrapper(
                data.getValue().getItemCode()));
        importNameColumn.setCellValueFactory(data -> new ReadOnlyStringWrapper(
                data.getValue().getItemName()));
        importCategoryColumn.setCellValueFactory(data -> new ReadOnlyStringWrapper(
                data.getValue().getCategory()));
        importSpecificationColumn.setCellValueFactory(data -> new ReadOnlyStringWrapper(
                data.getValue().getSpecification()));
        importUnitColumn.setCellValueFactory(data -> new ReadOnlyStringWrapper(
                data.getValue().getUnit()));
        importPriceColumn.setCellValueFactory(data -> new ReadOnlyStringWrapper(
                data.getValue().getReferenceUnitPrice().toPlainString()));
        importStatusColumn.setCellValueFactory(data -> new ReadOnlyStringWrapper(
                data.getValue().getStatus().getDisplayName()));
        importMessageColumn.setCellValueFactory(data -> new ReadOnlyStringWrapper(
                data.getValue().getMessage()));

        importTable.setRowFactory(table -> new TableRow<>() {
            @Override
            protected void updateItem(CatalogImportRow row, boolean empty) {
                super.updateItem(row, empty);
                setStyle("");
                if (!empty && row != null) {
                    if (row.getStatus() == CatalogImportStatus.ERROR) {
                        setStyle("-fx-background-color: #fee2e2;");
                    } else if (row.getStatus() == CatalogImportStatus.DUPLICATE) {
                        setStyle("-fx-background-color: #fef3c7;");
                    }
                }
            }
        });
        confirmImportButton.setDisable(true);
    }

    @FXML
    private void onChooseImportFileButtonClick() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("選擇商品主檔 Excel");
        chooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("Excel 活頁簿 (*.xlsx)", "*.xlsx"));
        File file = chooser.showOpenDialog(itemTable.getScene().getWindow());
        if (file == null) return;

        selectedImportFile = file;
        currentImportPreview = null;
        importFileField.setText(file.getAbsolutePath());
        importTable.getItems().clear();
        importSummaryLabel.setText("已選擇檔案，請按「檢查並預覽」");
        confirmImportButton.setDisable(true);
        clearMessage();
    }

    @FXML
    private void onPreviewImportButtonClick() {
        if (selectedImportFile == null) {
            showError("請先選擇 Excel 檔案");
            return;
        }

        setImportBusy(true, "正在讀取與檢查 Excel...");
        Task<CatalogImportPreview> task = new Task<>() {
            @Override
            protected CatalogImportPreview call() throws Exception {
                return catalogImportService.preview(currentUser, selectedImportFile);
            }
        };
        task.setOnSucceeded(event -> {
            currentImportPreview = task.getValue();
            importTable.getItems().setAll(currentImportPreview.getRows());
            updateImportSummary(currentImportPreview);
            setImportBusy(false, null);
            confirmImportButton.setDisable(currentImportPreview.getReadyCount() == 0);
            showSuccess("Excel 檢查完成，尚未寫入資料庫");
        });
        task.setOnFailed(event -> {
            setImportBusy(false, null);
            confirmImportButton.setDisable(true);
            Throwable error = task.getException();
            showError(error instanceof CatalogImportException
                    ? error.getMessage()
                    : "讀取 Excel 時發生錯誤");
            error.printStackTrace();
        });
        Thread thread = new Thread(task, "catalog-import-preview");
        thread.setDaemon(true);
        thread.start();
    }

    @FXML
    private void onConfirmImportButtonClick() {
        if (currentImportPreview == null || currentImportPreview.getReadyCount() == 0) {
            showError("目前沒有可匯入的資料");
            return;
        }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.initOwner(itemTable.getScene().getWindow());
        confirm.setTitle("確認匯入商品");
        confirm.setHeaderText("確定要匯入 "
                + currentImportPreview.getReadyCount() + " 筆商品嗎？");
        confirm.setContentText("錯誤與重複資料不會寫入。匯入過程使用交易，失敗時會全部取消。");
        if (confirm.showAndWait().filter(ButtonType.OK::equals).isEmpty()) return;

        setImportBusy(true, "正在寫入資料庫...");
        Task<Integer> task = new Task<>() {
            @Override
            protected Integer call() throws Exception {
                return catalogImportService.importReadyRows(
                        currentUser, currentImportPreview);
            }
        };
        task.setOnSucceeded(event -> {
            int inserted = task.getValue();
            setImportBusy(false, null);
            confirmImportButton.setDisable(true);
            showSuccess("商品匯入完成，共新增 " + inserted + " 筆");
            importSummaryLabel.setText("匯入完成：新增 " + inserted + " 筆。若要再次匯入，請重新檢查檔案。");
            loadItems();
            currentImportPreview = null;
        });
        task.setOnFailed(event -> {
            setImportBusy(false, null);
            Throwable error = task.getException();
            showError(error instanceof CatalogImportException
                    ? error.getMessage()
                    : "匯入資料庫時發生錯誤，資料已取消寫入");
            error.printStackTrace();
        });
        Thread thread = new Thread(task, "catalog-import-save");
        thread.setDaemon(true);
        thread.start();
    }

    private void updateImportSummary(CatalogImportPreview preview) {
        importSummaryLabel.setText(
                "總計 " + preview.getRows().size()
                        + " 筆｜可匯入 " + preview.getReadyCount()
                        + " 筆｜已存在 " + preview.getDuplicateCount()
                        + " 筆｜錯誤 " + preview.getErrorCount() + " 筆"
        );
    }

    private void setImportBusy(boolean busy, String text) {
        chooseImportFileButton.setDisable(busy);
        previewImportButton.setDisable(busy);
        confirmImportButton.setDisable(busy || currentImportPreview == null
                || currentImportPreview.getReadyCount() == 0);
        if (text != null) importSummaryLabel.setText(text);
    }

    private void configureTable() {
        codeColumn.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(data.getValue().getItemCode()));
        nameColumn.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(data.getValue().getItemName()));
        categoryColumn.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(data.getValue().getProductTypeCode() == null
                        ? empty(data.getValue().getCategory())
                        : data.getValue().getProductTypeCode() + " - "
                            + data.getValue().getProductTypeName()));
        categoryOneColumn.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(empty(data.getValue().getCategoryOneDisplay())));
        categoryTwoColumn.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(empty(data.getValue().getCategoryTwoDisplay())));
        categoryThreeColumn.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(empty(data.getValue().getCategoryThreeDisplay())));
        specificationColumn.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(empty(data.getValue().getSpecification())));
        unitColumn.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(data.getValue().getPurchaseUnitName() == null
                        ? data.getValue().getUnit()
                        : data.getValue().getUnit() + " - "
                            + data.getValue().getPurchaseUnitName()));
        conversionUnitColumn.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(empty(data.getValue().getConversionUnitDisplay())));
        priceColumn.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(
                        data.getValue().getCurrencyCode() + " "
                                + data.getValue().getReferenceUnitPrice().toPlainString()));
        supplierColumn.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(empty(data.getValue().getDefaultSupplierName())));
        activeColumn.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(data.getValue().isActive() ? "啟用" : "停用"));

        actionColumn.setCellFactory(column -> new TableCell<>() {
            private final Button editButton = new Button("修改");
            private final Button activeButton = new Button();
            private final HBox buttons = new HBox(8, editButton, activeButton);

            {
                editButton.setOnAction(event ->
                        showEditDialog(getRowItem()));
                activeButton.setOnAction(event ->
                        changeStatus(getRowItem()));
            }

            private CatalogItem getRowItem() {
                return getTableView().getItems().get(getIndex());
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || getIndex() >= getTableView().getItems().size()) {
                    setGraphic(null);
                    return;
                }

                CatalogItem catalogItem = getRowItem();
                activeButton.setText(catalogItem.isActive() ? "停用" : "啟用");
                activeButton.setStyle(catalogItem.isActive()
                        ? "-fx-text-fill: #b91c1c;"
                        : "-fx-text-fill: #15803d;");
                setGraphic(buttons);
            }
        });
    }

    private void configureOptions() {
        if (canManage) {
            statusComboBox.getItems().setAll("啟用", "停用", "全部");
        } else {
            statusComboBox.getItems().setAll("啟用");
        }
        statusComboBox.setValue("啟用");
        statusComboBox.valueProperty().addListener(
                (observable, oldValue, newValue) -> loadItems());

        currencyComboBox.getItems().setAll("TWD", "USD", "JPY", "EUR", "CNY");
        currencyComboBox.setValue("TWD");

        supplierComboBox.setConverter(supplierConverter());
    }

    private StringConverter<Supplier> supplierConverter() {
        return new StringConverter<>() {
            @Override
            public String toString(Supplier supplier) {
                return supplier == null ? "" : supplier.getSupplierCode()
                        + " - " + supplier.getSupplierName();
            }

            @Override
            public Supplier fromString(String text) {
                return null;
            }
        };
    }

    private void loadSuppliers() {
        try {
            activeSuppliers = supplierRepository.findAllActive();
            supplierComboBox.getItems().setAll(activeSuppliers);
        } catch (SQLException exception) {
            showError("無法載入供應商資料");
            exception.printStackTrace();
        }
    }

    @FXML
    private void onSearchButtonClick() {
        loadItems();
    }

    @FXML
    private void onClearSearchButtonClick() {
        searchField.clear();
        statusComboBox.setValue("啟用");
        loadItems();
    }

    private void loadItems() {
        try {
            String status = statusComboBox.getValue();
            boolean includeInactive = canManage && !"啟用".equals(status);

            List<CatalogItem> results = catalogItemRepository.search(
                    searchField == null ? "" : searchField.getText(),
                    includeInactive
            );

            if ("停用".equals(status)) {
                results = results.stream()
                        .filter(item -> !item.isActive())
                        .toList();
            }

            itemTable.getItems().setAll(results);
            resultLabel.setText("顯示 " + results.size() + " 筆品項");

        } catch (SQLException exception) {
            showError("查詢品項失敗");
            exception.printStackTrace();
        }
    }

    @FXML
    private void onCreateButtonClick() {
        clearMessage();
        try {
            long id = catalogItemService.createWithReferences(
                    currentUser,
                    itemCodeField.getText(),
                    itemNameField.getText(),
                    productTypeComboBox.getValue(),
                    categoryOneComboBox.getValue(),
                    categoryTwoComboBox.getValue(),
                    categoryThreeComboBox.getValue(),
                    specificationArea.getText(),
                    purchaseUnitComboBox.getValue(),
                    conversionUnitComboBox.getValue(),
                    priceField.getText(),
                    currencyComboBox.getValue(),
                    supplierComboBox.getValue(),
                    remarkArea.getText()
            );

            clearForm();
            loadItems();
            showSuccess("品項新增成功，ID：" + id);

        } catch (CatalogItemManagementException exception) {
            showError(exception.getMessage());
        } catch (SQLException exception) {
            if (exception.getErrorCode() == 1062) {
                showError("品項代碼已經存在");
            } else {
                showError("新增品項時發生資料庫錯誤");
                exception.printStackTrace();
            }
        }
    }

    private void showEditDialog(CatalogItem item) {
        TextField name = new TextField(item.getItemName());
        ComboBox<ProductType> productType = new ComboBox<>(); productType.setConverter(displayConverter(ProductType::getDisplayName));
        productType.getItems().setAll(productTypeComboBox.getItems());
        productType.getItems().stream().filter(v->item.getProductTypeId()!=null&&v.getId()==item.getProductTypeId()).findFirst().ifPresent(productType::setValue);
        ComboBox<ProductCategory> one=new ComboBox<>(),two=new ComboBox<>(),three=new ComboBox<>();
        one.setConverter(displayConverter(ProductCategory::getDisplayName));two.setConverter(displayConverter(ProductCategory::getDisplayName));three.setConverter(displayConverter(ProductCategory::getDisplayName));
        one.getItems().setAll(categoryOptions.stream().filter(v->v.getLevel()==1).toList());
        one.getItems().stream().filter(v->item.getCategoryLevelOneId()!=null&&v.getId()==item.getCategoryLevelOneId()).findFirst().ifPresent(one::setValue);
        if(one.getValue()!=null)loadAllowedCategories(two,one.getValue(),2);
        two.getItems().stream().filter(v->item.getCategoryLevelTwoId()!=null&&v.getId()==item.getCategoryLevelTwoId()).findFirst().ifPresent(two::setValue);
        if(item.getCategoryLevelTwoId()==null){two.getItems().add(0,NO_MIDDLE_CATEGORY);two.setValue(NO_MIDDLE_CATEGORY);}
        if(two.getValue()!=null)loadAllowedThirdCategories(three,one.getValue(),two.getValue());
        three.getItems().stream().filter(v->item.getCategoryLevelThreeId()!=null&&v.getId()==item.getCategoryLevelThreeId()).findFirst().ifPresent(three::setValue);
        one.valueProperty().addListener((o,a,b)->{two.setValue(null);three.setValue(null);loadAllowedCategories(two,b,2);});
        two.valueProperty().addListener((o,a,b)->{three.setValue(null);loadAllowedThirdCategories(three,one.getValue(),b);});
        TextArea specification = new TextArea(empty(item.getSpecification()));
        specification.setPrefRowCount(2);
        ComboBox<MeasurementUnit> purchaseUnit=new ComboBox<>(),conversionUnit=new ComboBox<>();
        purchaseUnit.setConverter(displayConverter(MeasurementUnit::getDisplayName));conversionUnit.setConverter(displayConverter(MeasurementUnit::getDisplayName));
        purchaseUnit.getItems().setAll(purchaseUnitComboBox.getItems());conversionUnit.getItems().setAll(conversionUnitComboBox.getItems());
        purchaseUnit.getItems().stream().filter(v->item.getPurchaseUnitId()!=null&&v.getId()==item.getPurchaseUnitId()).findFirst().ifPresent(purchaseUnit::setValue);
        conversionUnit.getItems().stream().filter(v->item.getConversionUnitId()!=null&&v.getId()==item.getConversionUnitId()).findFirst().ifPresent(conversionUnit::setValue);
        TextField price = new TextField(item.getReferenceUnitPrice().toPlainString());
        ComboBox<String> currency = new ComboBox<>();
        currency.getItems().setAll("TWD", "USD", "JPY", "EUR", "CNY");
        currency.setValue(item.getCurrencyCode());
        ComboBox<Supplier> supplier = new ComboBox<>();
        supplier.setConverter(supplierConverter());
        supplier.getItems().setAll(activeSuppliers);
        activeSuppliers.stream()
                .filter(value -> item.getDefaultSupplierId() != null
                        && value.getId() == item.getDefaultSupplierId())
                .findFirst().ifPresent(supplier::setValue);
        TextArea remark = new TextArea(empty(item.getRemark()));
        remark.setPrefRowCount(2);

        GridPane form = new GridPane();
        form.setHgap(12);
        form.setVgap(10);
        form.setPadding(new Insets(10));
        form.add(new Label("品項代碼"), 0, 0);
        form.add(new Label(item.getItemCode()), 1, 0);
        form.add(new Label("品名"), 0, 1); form.add(name, 1, 1);
        form.add(new Label("品項類型"),0,2);form.add(productType,1,2);
        form.add(new Label("大分類"),0,3);form.add(one,1,3);form.add(new Label("中分類"),0,4);form.add(two,1,4);form.add(new Label("小分類"),0,5);form.add(three,1,5);
        form.add(new Label("規格"), 0, 6); form.add(specification, 1, 6);
        form.add(new Label("採購單位"), 0, 7); form.add(purchaseUnit, 1, 7);
        form.add(new Label("轉換單位"),0,8);form.add(conversionUnit,1,8);
        form.add(new Label("參考價格"), 0, 9); form.add(price, 1, 9);
        form.add(new Label("幣別"), 0, 10); form.add(currency, 1, 10);
        form.add(new Label("供應商"), 0, 11); form.add(supplier, 1, 11);
        form.add(new Label("備註"), 0, 12); form.add(remark, 1, 12);

        ButtonType save = new ButtonType("儲存修改", ButtonBar.ButtonData.OK_DONE);
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.initOwner(itemTable.getScene().getWindow());
        dialog.setTitle("修改品項");
        dialog.setHeaderText(item.getItemCode() + " - " + item.getItemName());
        dialog.getDialogPane().setContent(form);
        dialog.getDialogPane().getButtonTypes().addAll(save, ButtonType.CANCEL);

        if (dialog.showAndWait().filter(save::equals).isEmpty()) return;

        try {
            catalogItemService.updateWithReferences(currentUser,item,name.getText(),productType.getValue(),
                    one.getValue(),two.getValue(),three.getValue(),specification.getText(),purchaseUnit.getValue(),
                    conversionUnit.getValue(),price.getText(),currency.getValue(),supplier.getValue(),remark.getText());
            loadItems();
            showSuccess("品項修改成功：" + item.getItemCode());
        } catch (CatalogItemManagementException exception) {
            showError(exception.getMessage());
        } catch (SQLException exception) {
            showError("修改品項時發生資料庫錯誤");
            exception.printStackTrace();
        }
    }

    private void changeStatus(CatalogItem item) {
        boolean newStatus = !item.isActive();
        String action = newStatus ? "啟用" : "停用";
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("確認" + action + "品項");
        alert.setHeaderText("確定要" + action + "「" + item.getItemName() + "」嗎？");

        if (alert.showAndWait().filter(ButtonType.OK::equals).isEmpty()) return;

        try {
            catalogItemService.changeActiveStatus(currentUser, item, newStatus);
            loadItems();
            showSuccess("品項已" + action + "：" + item.getItemCode());
        } catch (CatalogItemManagementException exception) {
            showError(exception.getMessage());
        } catch (SQLException exception) {
            showError("更新品項狀態失敗");
            exception.printStackTrace();
        }
    }

    @FXML
    private void onBackButtonClick() {
        try {
            FXMLLoader loader = new FXMLLoader(
                    CatalogManagementController.class.getResource(
                            "/com/company/erp/purchaseerp/dashboard-view.fxml"));
            Parent root = loader.load();
            Scene scene = itemTable.getScene();
            scene.setRoot(root);
            ((Stage) scene.getWindow()).setTitle("請採管理系統");
        } catch (IOException exception) {
            showError("無法返回主畫面");
            exception.printStackTrace();
        }
    }

    private void clearForm() {
        itemCodeField.clear(); itemNameField.clear(); productTypeComboBox.setValue(null);
        categoryOneComboBox.setValue(null);categoryTwoComboBox.setValue(null);categoryThreeComboBox.setValue(null);
        specificationArea.clear(); purchaseUnitComboBox.setValue(null);conversionUnitComboBox.setValue(null);priceField.clear();
        currencyComboBox.setValue("TWD"); supplierComboBox.setValue(null);
        remarkArea.clear(); itemCodeField.requestFocus();
    }

    private String empty(String value) { return value == null ? "" : value; }
    private void clearMessage() { messageLabel.setText(""); messageLabel.setStyle(""); }
    private void showSuccess(String value) { messageLabel.setStyle("-fx-text-fill: #15803d;"); messageLabel.setText(value); }
    private void showError(String value) { messageLabel.setStyle("-fx-text-fill: #b91c1c;"); messageLabel.setText(value); }
}
