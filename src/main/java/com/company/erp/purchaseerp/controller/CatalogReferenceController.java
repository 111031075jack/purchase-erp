package com.company.erp.purchaseerp.controller;

import com.company.erp.purchaseerp.model.MeasurementUnit;
import com.company.erp.purchaseerp.model.ProductCategory;
import com.company.erp.purchaseerp.model.User;
import com.company.erp.purchaseerp.model.ProductType;
import com.company.erp.purchaseerp.repository.MeasurementUnitRepository;
import com.company.erp.purchaseerp.repository.ProductCategoryRepository;
import com.company.erp.purchaseerp.repository.ProductTypeRepository;
import com.company.erp.purchaseerp.service.ReferenceDataException;
import com.company.erp.purchaseerp.service.ReferenceDataService;
import com.company.erp.purchaseerp.session.UserSession;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.util.StringConverter;

import java.io.IOException;
import java.sql.SQLException;
import java.util.List;
import java.util.Locale;

public class CatalogReferenceController {
    @FXML private Label messageLabel;
    @FXML private TextField categorySearchField;
    @FXML private ToggleButton bigCategoryButton;
    @FXML private ToggleButton middleCategoryButton;
    @FXML private ToggleButton smallCategoryButton;
    @FXML private ComboBox<String> categoryStatusComboBox;
    @FXML private Label categoryResultLabel;
    @FXML private TableView<ProductCategory> categoryTable;
    @FXML private TableColumn<ProductCategory, String> categoryLevelColumn;
    @FXML private TableColumn<ProductCategory, String> categoryCodeColumn;
    @FXML private TableColumn<ProductCategory, String> categoryNameColumn;
    @FXML private TableColumn<ProductCategory, String> categoryParentColumn;
    @FXML private TableColumn<ProductCategory, String> categoryActiveColumn;
    @FXML private TableColumn<ProductCategory, Void> categoryActionColumn;
    @FXML private ComboBox<String> categoryLevelComboBox;
    @FXML private ComboBox<ProductCategory> categoryParentComboBox;
    @FXML private TextField categoryCodeField;
    @FXML private TextField categoryNameField;

    @FXML private TextField unitSearchField;
    @FXML private ComboBox<String> unitStatusComboBox;
    @FXML private Label unitResultLabel;
    @FXML private TableView<MeasurementUnit> unitTable;
    @FXML private TableColumn<MeasurementUnit, String> unitCodeColumn;
    @FXML private TableColumn<MeasurementUnit, String> unitNameColumn;
    @FXML private TableColumn<MeasurementUnit, String> unitActiveColumn;
    @FXML private TableColumn<MeasurementUnit, Void> unitActionColumn;
    @FXML private TextField unitCodeField;
    @FXML private TextField unitNameField;
    @FXML private TableView<ProductType> productTypeTable;
    @FXML private TableColumn<ProductType,String> productTypeCodeColumn;
    @FXML private TableColumn<ProductType,String> productTypeNameColumn;
    @FXML private TableColumn<ProductType,String> productTypeLotColumn;
    @FXML private TableColumn<ProductType,String> productTypeExpiryColumn;
    @FXML private TableColumn<ProductType,Void> productTypeActionColumn;

    private final ProductCategoryRepository categoryRepository = new ProductCategoryRepository();
    private final MeasurementUnitRepository unitRepository = new MeasurementUnitRepository();
    private final ReferenceDataService service = new ReferenceDataService();
    private final ProductTypeRepository productTypeRepository = new ProductTypeRepository();
    private User currentUser;
    private List<ProductCategory> categories = List.of();
    private List<MeasurementUnit> units = List.of();
    private int visibleCategoryLevel = 1;

    @FXML private void initialize() {
        currentUser = UserSession.requireCurrentUser();
        configureCategoryTable(); configureUnitTable(); configureOptions();
        configureProductTypeTable(); reloadCategories(); reloadUnits(); reloadProductTypes();
    }

    private void configureProductTypeTable() {
        productTypeCodeColumn.setCellValueFactory(d -> new ReadOnlyStringWrapper(d.getValue().getCode()));
        productTypeNameColumn.setCellValueFactory(d -> new ReadOnlyStringWrapper(d.getValue().getName()));
        productTypeLotColumn.setCellValueFactory(d -> new ReadOnlyStringWrapper(d.getValue().isLotTrackingRequired()?"需要":"不需要"));
        productTypeExpiryColumn.setCellValueFactory(d -> new ReadOnlyStringWrapper(d.getValue().isExpiryTrackingRequired()?"需要":"不需要"));
        productTypeActionColumn.setCellFactory(c -> new TableCell<>() { final Button button=new Button("修改設定");
            { button.setOnAction(e -> editProductType(getTableView().getItems().get(getIndex()))); }
            @Override protected void updateItem(Void i,boolean empty){super.updateItem(i,empty);setGraphic(empty?null:button);} });
    }

    private void reloadProductTypes(){ try{productTypeTable.getItems().setAll(productTypeRepository.findAll());}
        catch(SQLException e){error("無法讀取品項類型，請執行對照資料 SQL");e.printStackTrace();}}
    private void editProductType(ProductType value){
        TextField name=new TextField(value.getName()); CheckBox lot=new CheckBox("需要批號管理"); lot.setSelected(value.isLotTrackingRequired());
        CheckBox expiry=new CheckBox("需要效期管理"); expiry.setSelected(value.isExpiryTrackingRequired());
        VBox form=new VBox(10,new Label("類型名稱"),name,lot,expiry); Dialog<ButtonType> dialog=new Dialog<>();
        ButtonType save=new ButtonType("儲存",ButtonBar.ButtonData.OK_DONE); dialog.setTitle("修改品項類型");dialog.setHeaderText(value.getCode());
        dialog.getDialogPane().setContent(form);dialog.getDialogPane().getButtonTypes().addAll(save,ButtonType.CANCEL);
        if(dialog.showAndWait().filter(save::equals).isEmpty())return;
        try{String n=name.getText().trim();if(n.isEmpty())throw new IllegalArgumentException("名稱不可空白");productTypeRepository.update(value.getId(),n,lot.isSelected(),expiry.isSelected());reloadProductTypes();success("品項類型已更新");}
        catch(Exception e){error(e.getMessage());}
    }

    private void configureOptions() {
        categoryStatusComboBox.getItems().setAll("啟用", "停用", "全部");
        unitStatusComboBox.getItems().setAll("啟用", "停用", "全部");
        categoryStatusComboBox.setValue("全部"); unitStatusComboBox.setValue("全部");
        categoryStatusComboBox.valueProperty().addListener((o,a,b) -> filterCategories());
        unitStatusComboBox.valueProperty().addListener((o,a,b) -> filterUnits());
        categoryLevelComboBox.getItems().setAll("1－大分類", "2－中分類", "3－小分類");
        categoryLevelComboBox.setValue("1－大分類");
        categoryLevelComboBox.valueProperty().addListener((o,a,b) -> updateParentChoices());
        categoryParentComboBox.setConverter(new StringConverter<>() {
            public String toString(ProductCategory value) { return value == null ? "" : value.getDisplayName(); }
            public ProductCategory fromString(String value) { return null; }
        });
        ToggleGroup categoryLevels = new ToggleGroup();
        bigCategoryButton.setToggleGroup(categoryLevels);
        middleCategoryButton.setToggleGroup(categoryLevels);
        smallCategoryButton.setToggleGroup(categoryLevels);
        bigCategoryButton.setSelected(true);
    }

    private void configureCategoryTable() {
        categoryLevelColumn.setCellValueFactory(d -> new ReadOnlyStringWrapper(switch (d.getValue().getLevel()) {
            case 1 -> "大分類"; case 2 -> "中分類"; default -> "小分類";
        }));
        categoryCodeColumn.setCellValueFactory(d -> new ReadOnlyStringWrapper(d.getValue().getCode()));
        categoryNameColumn.setCellValueFactory(d -> new ReadOnlyStringWrapper(displayCategoryName(d.getValue())));
        categoryParentColumn.setCellValueFactory(d -> new ReadOnlyStringWrapper(d.getValue().getParentId() == null
                ? "—" : d.getValue().getParentCode() + " - "
                    + (d.getValue().getParentName() != null
                        && d.getValue().getParentName().startsWith("待補名稱")
                        ? "⚠ 無對照" : d.getValue().getParentName())));
        categoryActiveColumn.setCellValueFactory(d -> new ReadOnlyStringWrapper(d.getValue().isActive() ? "啟用" : "停用"));
        categoryActionColumn.setCellFactory(column -> categoryActions());
    }

    private TableCell<ProductCategory, Void> categoryActions() {
        return new TableCell<>() {
            final Button edit = new Button("修改名稱"); final Button toggle = new Button();
            final HBox box = new HBox(8, edit, toggle);
            { edit.setOnAction(e -> editCategory(row())); toggle.setOnAction(e -> toggleCategory(row())); }
            private ProductCategory row() { return getTableView().getItems().get(getIndex()); }
            @Override protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || getIndex() >= getTableView().getItems().size()) { setGraphic(null); return; }
                toggle.setText(row().isActive() ? "停用" : "啟用"); setGraphic(box);
            }
        };
    }

    private void configureUnitTable() {
        unitCodeColumn.setCellValueFactory(d -> new ReadOnlyStringWrapper(d.getValue().getCode()));
        unitNameColumn.setCellValueFactory(d -> new ReadOnlyStringWrapper(d.getValue().getName()));
        unitActiveColumn.setCellValueFactory(d -> new ReadOnlyStringWrapper(d.getValue().isActive() ? "啟用" : "停用"));
        unitActionColumn.setCellFactory(column -> new TableCell<>() {
            final Button edit = new Button("修改名稱"); final Button toggle = new Button();
            final HBox box = new HBox(8, edit, toggle);
            { edit.setOnAction(e -> editUnit(row())); toggle.setOnAction(e -> toggleUnit(row())); }
            private MeasurementUnit row() { return getTableView().getItems().get(getIndex()); }
            @Override protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || getIndex() >= getTableView().getItems().size()) { setGraphic(null); return; }
                toggle.setText(row().isActive() ? "停用" : "啟用"); setGraphic(box);
            }
        });
    }

    @FXML private void onSearchCategoryClick() { filterCategories(); }
    @FXML private void onClearCategoryClick() { categorySearchField.clear(); categoryStatusComboBox.setValue("全部"); filterCategories(); }
    @FXML private void onSearchUnitClick() { filterUnits(); }
    @FXML private void onClearUnitClick() { unitSearchField.clear(); unitStatusComboBox.setValue("全部"); filterUnits(); }
    @FXML private void onShowBigCategories() { showCategoryLevel(1); }
    @FXML private void onShowMiddleCategories() { showCategoryLevel(2); }
    @FXML private void onShowSmallCategories() { showCategoryLevel(3); }

    private void showCategoryLevel(int level) {
        visibleCategoryLevel = level;
        categoryLevelComboBox.setValue(switch (level) {
            case 1 -> "1－大分類"; case 2 -> "2－中分類"; default -> "3－小分類";
        });
        filterCategories();
    }

    @FXML private void onCreateCategoryClick() {
        try {
            long id = service.createCategory(currentUser, categoryCodeField.getText(), categoryNameField.getText(),
                    selectedLevel(), categoryParentComboBox.getValue());
            categoryCodeField.clear(); categoryNameField.clear(); reloadCategories();
            success("分類新增成功，ID：" + id);
        } catch (ReferenceDataException e) { error(e.getMessage()); }
        catch (SQLException e) { error(e.getErrorCode() == 1062 ? "相同分類路徑下的代碼已存在" : "新增分類失敗"); e.printStackTrace(); }
    }

    @FXML private void onCreateUnitClick() {
        try {
            long id = service.createUnit(currentUser, unitCodeField.getText(), unitNameField.getText());
            unitCodeField.clear(); unitNameField.clear(); reloadUnits(); success("單位新增成功，ID：" + id);
        } catch (ReferenceDataException e) { error(e.getMessage()); }
        catch (SQLException e) { error(e.getErrorCode() == 1062 ? "單位代碼已存在" : "新增單位失敗"); e.printStackTrace(); }
    }

    private void editCategory(ProductCategory value) {
        TextInputDialog dialog = new TextInputDialog(value.getName()); dialog.setTitle("修改分類名稱");
        dialog.setHeaderText(value.getDisplayName()); dialog.setContentText("新名稱：");
        dialog.showAndWait().ifPresent(name -> { try { service.updateCategory(currentUser, value, name); reloadCategories(); success("分類名稱已更新"); }
        catch (Exception e) { error(e.getMessage()); } });
    }

    private void editUnit(MeasurementUnit value) {
        TextInputDialog dialog = new TextInputDialog(value.getName()); dialog.setTitle("修改單位名稱");
        dialog.setHeaderText(value.getDisplayName()); dialog.setContentText("新名稱：");
        dialog.showAndWait().ifPresent(name -> { try { service.updateUnit(currentUser, value, name); reloadUnits(); success("單位名稱已更新"); }
        catch (Exception e) { error(e.getMessage()); } });
    }

    private void toggleCategory(ProductCategory value) { try { service.changeCategoryStatus(currentUser, value, !value.isActive()); reloadCategories(); success("分類狀態已更新"); }
    catch (Exception e) { error(e.getMessage()); } }
    private void toggleUnit(MeasurementUnit value) { try { service.changeUnitStatus(currentUser, value, !value.isActive()); reloadUnits(); success("單位狀態已更新"); }
    catch (Exception e) { error(e.getMessage()); } }

    private void reloadCategories() { try { categories = categoryRepository.findAll(); filterCategories(); updateParentChoices(); }
    catch (SQLException e) { error("無法讀取分類，請先執行 catalog_reference_schema.sql"); e.printStackTrace(); } }
    private void reloadUnits() { try { units = unitRepository.findAll(); filterUnits(); }
    catch (SQLException e) { error("無法讀取單位，請先執行 catalog_reference_schema.sql"); e.printStackTrace(); } }

    private void filterCategories() {
        String keyword = normalized(categorySearchField.getText()); String status = categoryStatusComboBox.getValue();
        List<ProductCategory> result = categories.stream()
                .filter(v -> v.getLevel() == visibleCategoryLevel)
                .filter(v -> matchesStatus(v.isActive(), status))
                .filter(v -> keyword.isEmpty() || normalized(v.getCode()+" "+v.getName()+" "+v.getParentCode()+" "+v.getParentName()).contains(keyword)).toList();
        categoryTable.getItems().setAll(result); categoryResultLabel.setText("顯示 " + result.size() + " 筆分類");
    }
    private void filterUnits() {
        String keyword = normalized(unitSearchField.getText()); String status = unitStatusComboBox.getValue();
        List<MeasurementUnit> result = units.stream().filter(v -> matchesStatus(v.isActive(), status))
                .filter(v -> keyword.isEmpty() || normalized(v.getCode()+" "+v.getName()).contains(keyword)).toList();
        unitTable.getItems().setAll(result); unitResultLabel.setText("顯示 " + result.size() + " 筆單位");
    }
    private void updateParentChoices() {
        int level = selectedLevel(); ProductCategory selected = categoryParentComboBox.getValue();
        if (level == 1) { categoryParentComboBox.getItems().clear(); categoryParentComboBox.setValue(null); categoryParentComboBox.setDisable(true); return; }
        categoryParentComboBox.setDisable(false); categoryParentComboBox.getItems().setAll(categories.stream()
                .filter(ProductCategory::isActive).filter(v -> v.getLevel() == level - 1).toList());
        if (selected != null && categoryParentComboBox.getItems().contains(selected)) categoryParentComboBox.setValue(selected);
        else categoryParentComboBox.setValue(null);
    }
    private int selectedLevel() { String value = categoryLevelComboBox.getValue(); return value == null ? 1 : Character.digit(value.charAt(0), 10); }
    private boolean matchesStatus(boolean active, String status) { return "全部".equals(status) || (active && "啟用".equals(status)) || (!active && "停用".equals(status)); }
    private String normalized(String v) { return v == null ? "" : v.toLowerCase(Locale.ROOT); }
    private String displayCategoryName(ProductCategory value) {
        return value.getName() != null && value.getName().startsWith("待補名稱")
                ? "⚠ 無對照，請確認來源資料" : value.getName();
    }

    @FXML private void onBackButtonClick() {
        try { Parent root = new FXMLLoader(getClass().getResource("/com/company/erp/purchaseerp/hello-view.fxml")).load();
            Scene scene = categoryTable.getScene(); scene.setRoot(root); ((Stage) scene.getWindow()).setTitle("請採管理系統"); }
        catch (IOException e) { error("無法返回主畫面"); e.printStackTrace(); }
    }
    private void success(String v) { messageLabel.setStyle("-fx-text-fill:#15803d;"); messageLabel.setText(v); }
    private void error(String v) { messageLabel.setStyle("-fx-text-fill:#b91c1c;"); messageLabel.setText(v == null ? "操作失敗" : v); }
}
