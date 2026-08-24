package com.company.erp.purchaseerp.controller;

import com.company.erp.purchaseerp.WindowManager;
import com.company.erp.purchaseerp.model.Department;
import com.company.erp.purchaseerp.model.Position;
import com.company.erp.purchaseerp.model.User;
import com.company.erp.purchaseerp.repository.DepartmentRepository;
import com.company.erp.purchaseerp.repository.PositionRepository;
import com.company.erp.purchaseerp.service.DepartmentManagementException;
import com.company.erp.purchaseerp.service.DepartmentService;
import com.company.erp.purchaseerp.service.PositionManagementException;
import com.company.erp.purchaseerp.service.PositionService;
import com.company.erp.purchaseerp.session.UserSession;
import javafx.application.Platform;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.GridPane;
import javafx.geometry.Insets;
import javafx.stage.Stage;

import java.io.IOException;
import java.sql.SQLException;
import java.util.List;
import java.util.Locale;

public class HelloController {

    @FXML
    private TableView<Department> departmentTable;

    @FXML
    private TableColumn<Department, Long> idColumn;

    @FXML
    private TableColumn<Department, String> codeColumn;

    @FXML
    private TableColumn<Department, String> nameColumn;

    @FXML
    private TableColumn<Department, String> activeColumn;

    @FXML
    private TableColumn<Department, Void> departmentActionColumn;

    @FXML
    private TableView<Position> positionTable;

    @FXML
    private TableColumn<Position, String> positionCodeColumn;

    @FXML
    private TableColumn<Position, String> positionNameColumn;

    @FXML
    private TableColumn<Position, Integer> positionLevelColumn;

    @FXML
    private TableColumn<Position, String> positionActiveColumn;

    @FXML
    private TableColumn<Position, Void> positionActionColumn;

    @FXML
    private Label statusLabel;

    @FXML
    private TextField departmentCodeField;

    @FXML
    private Button userManagementButton;

    @FXML
    private TextField departmentNameField;

    @FXML
    private Button logoutButton;

    @FXML
    private Button purchaseRequestButton;

    @FXML
    private TextField positionCodeField;

    @FXML
    private TextField positionNameField;

    @FXML
    private TextField positionLevelOrderField;

    @FXML
    private HBox positionManagementBox;



    private final DepartmentRepository departmentRepository =
            new DepartmentRepository();

    @FXML
    private HBox departmentManagementBox;

    private final DepartmentService departmentService =
            new DepartmentService();

    private final PositionRepository positionRepository =
            new PositionRepository();

    private final PositionService positionService =
            new PositionService();

    private User currentUser;

    @FXML
    private void initialize(){

        currentUser =
                UserSession.requireCurrentUser();

        boolean administrator =
                currentUser.isAdmin();

        if (userManagementButton != null) {
            userManagementButton.setVisible(administrator);
            userManagementButton.setManaged(administrator);
        }

        boolean canCreatePurchaseRequest =
                currentUser.hasRole("REQUESTER") || administrator;

        if (purchaseRequestButton != null) {
            purchaseRequestButton.setVisible(canCreatePurchaseRequest);
            purchaseRequestButton.setManaged(canCreatePurchaseRequest);
        }

        departmentManagementBox.setVisible(administrator);
        departmentManagementBox.setManaged(administrator);
        departmentActionColumn.setVisible(administrator);

        positionManagementBox.setVisible(administrator);
        positionManagementBox.setManaged(administrator);
        positionActionColumn.setVisible(administrator);

        idColumn.setCellValueFactory(data ->
                new ReadOnlyObjectWrapper<>(data.getValue().getId()));

        codeColumn.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(data.getValue().getCode()));

        nameColumn.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(data.getValue().getName()));

        activeColumn.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(
                        data.getValue().isActive() ? "啟用" : "停用"
                ));

        configureDepartmentActionColumn();

        configurePositionTable();

        loadDepartments();
        loadPositions();

    }

    @FXML
    private void onBackToDashboardClick() {
        try {
            Parent root = new FXMLLoader(HelloController.class.getResource(
                    "/com/company/erp/purchaseerp/dashboard-view.fxml")).load();
            Scene scene = departmentTable.getScene();
            scene.setRoot(root);
            ((Stage) scene.getWindow()).setTitle("請採管理系統");
        } catch (IOException exception) {
            showError("無法返回主畫面", exception.getMessage());
            exception.printStackTrace();
        }
    }

    private void configurePositionTable() {
        positionCodeColumn.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(
                        data.getValue().getCode()
                )
        );

        positionNameColumn.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(
                        data.getValue().getName()
                )
        );

        positionLevelColumn.setCellValueFactory(data ->
                new ReadOnlyObjectWrapper<>(
                        data.getValue().getLevelOrder()
                )
        );

        positionActiveColumn.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(
                        data.getValue().isActive()
                                ? "啟用"
                                : "停用"
                )
        );

        positionActionColumn.setCellFactory(column ->
                new TableCell<>() {
                    private final Button editButton =
                            new Button("修改");

                    private final Button activeButton =
                            new Button();

                    private final HBox buttons =
                            new HBox(8, editButton, activeButton);

                    {
                        editButton.setOnAction(event -> {
                            Position position = getTableView()
                                    .getItems().get(getIndex());
                            showEditPositionDialog(position);
                        });

                        activeButton.setOnAction(event -> {
                            Position position = getTableView()
                                    .getItems().get(getIndex());
                            changePositionStatus(position);
                        });
                    }

                    @Override
                    protected void updateItem(Void item, boolean empty) {
                        super.updateItem(item, empty);

                        if (empty || getIndex() >= getTableView()
                                .getItems().size()) {
                            setGraphic(null);
                            return;
                        }

                        Position position = getTableView()
                                .getItems().get(getIndex());

                        activeButton.setText(
                                position.isActive() ? "停用" : "啟用"
                        );
                        activeButton.setStyle(
                                position.isActive()
                                        ? "-fx-text-fill: #b91c1c;"
                                        : "-fx-text-fill: #15803d;"
                        );

                        setGraphic(buttons);
                    }
                }
        );
    }

    @FXML
    private void onAddPositionButtonClick() {
        try {
            positionService.createPosition(
                    currentUser,
                    positionCodeField.getText(),
                    positionNameField.getText(),
                    positionLevelOrderField.getText()
            );

            positionCodeField.clear();
            positionNameField.clear();
            positionLevelOrderField.clear();
            loadPositions();
            statusLabel.setText("職稱新增成功");
            positionCodeField.requestFocus();

        } catch (PositionManagementException exception) {
            showWarning(exception.getMessage());

        } catch (SQLException exception) {
            if (exception.getErrorCode() == 1062) {
                showWarning("此職稱代碼已經存在");
            } else {
                showError("新增職稱失敗", exception.getMessage());
                exception.printStackTrace();
            }
        }
    }

    private void showEditPositionDialog(Position position) {
        TextField nameField = new TextField(position.getName());
        TextField levelField = new TextField(
                String.valueOf(position.getLevelOrder())
        );

        GridPane form = new GridPane();
        form.setHgap(12);
        form.setVgap(12);
        form.setPadding(new Insets(10));
        form.add(new Label("職稱代碼"), 0, 0);
        form.add(new Label(position.getCode()), 1, 0);
        form.add(new Label("職稱名稱"), 0, 1);
        form.add(nameField, 1, 1);
        form.add(new Label("職級順序"), 0, 2);
        form.add(levelField, 1, 2);

        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.initOwner(positionTable.getScene().getWindow());
        dialog.setTitle("修改職稱");
        dialog.setHeaderText(
                "修改職稱「" + position.getName() + "」"
        );

        ButtonType saveButtonType = new ButtonType(
                "儲存修改",
                ButtonBar.ButtonData.OK_DONE
        );

        dialog.getDialogPane().setContent(form);
        dialog.getDialogPane().getButtonTypes().addAll(
                saveButtonType,
                ButtonType.CANCEL
        );

        if (dialog.showAndWait()
                .filter(saveButtonType::equals)
                .isEmpty()) {
            return;
        }

        try {
            positionService.updatePosition(
                    currentUser,
                    position,
                    nameField.getText(),
                    levelField.getText()
            );

            loadPositions();
            statusLabel.setText("職稱修改成功");

        } catch (PositionManagementException exception) {
            showWarning(exception.getMessage());

        } catch (SQLException exception) {
            showError("修改職稱失敗", exception.getMessage());
            exception.printStackTrace();
        }
    }

    private void changePositionStatus(Position position) {
        boolean newStatus = !position.isActive();
        String action = newStatus ? "啟用" : "停用";

        Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION);
        confirmation.setTitle("確認" + action + "職稱");
        confirmation.setHeaderText(
                "確定要" + action + "「"
                        + position.getName() + "」嗎？"
        );
        confirmation.setContentText(
                newStatus
                        ? "啟用後，可以重新指派此職稱。"
                        : "停用後，新增或修改使用者時不能選擇此職稱。"
        );

        if (confirmation.showAndWait()
                .filter(ButtonType.OK::equals)
                .isEmpty()) {
            return;
        }

        try {
            positionService.changePositionActiveStatus(
                    currentUser,
                    position,
                    newStatus
            );

            loadPositions();
            statusLabel.setText(
                    "職稱「" + position.getName()
                            + "」已" + action
            );

        } catch (PositionManagementException exception) {
            showWarning(exception.getMessage());

        } catch (SQLException exception) {
            showError("更新職稱狀態失敗", exception.getMessage());
            exception.printStackTrace();
        }
    }

    private void loadPositions() {
        try {
            List<Position> positions = positionRepository.findAll();
            positionTable.getItems().setAll(positions);

        } catch (SQLException exception) {
            showError("無法讀取職稱資料", exception.getMessage());
            exception.printStackTrace();
        }
    }

    private void configureDepartmentActionColumn() {
        departmentActionColumn.setCellFactory(column ->
                new TableCell<>() {
                    private final Button editButton =
                            new Button("修改名稱");

                    private final Button activeButton =
                            new Button();

                    private final HBox buttons =
                            new HBox(8, editButton, activeButton);

                    {
                        editButton.setOnAction(event -> {
                            Department department = getTableView()
                                    .getItems().get(getIndex());
                            showEditDepartmentDialog(department);
                        });

                        activeButton.setOnAction(event -> {
                            Department department = getTableView()
                                    .getItems().get(getIndex());
                            changeDepartmentStatus(department);
                        });
                    }

                    @Override
                    protected void updateItem(Void item, boolean empty) {
                        super.updateItem(item, empty);

                        if (empty || getIndex() >= getTableView()
                                .getItems().size()) {
                            setGraphic(null);
                            return;
                        }

                        Department department = getTableView()
                                .getItems().get(getIndex());

                        activeButton.setText(
                                department.isActive() ? "停用" : "啟用"
                        );

                        activeButton.setStyle(
                                department.isActive()
                                        ? "-fx-text-fill: #b91c1c;"
                                        : "-fx-text-fill: #15803d;"
                        );

                        setGraphic(buttons);
                    }
                }
        );
    }

    private void showEditDepartmentDialog(Department department) {
        TextInputDialog dialog = new TextInputDialog(
                department.getName()
        );

        dialog.initOwner(departmentTable.getScene().getWindow());
        dialog.setTitle("修改部門名稱");
        dialog.setHeaderText(
                department.getCode() + "－修改部門名稱"
        );
        dialog.setContentText("部門名稱：");

        dialog.showAndWait().ifPresent(name -> {
            try {
                departmentService.updateDepartmentName(
                        currentUser,
                        department,
                        name
                );

                loadDepartments();
                statusLabel.setText("部門名稱修改成功");

            } catch (DepartmentManagementException exception) {
                showWarning(exception.getMessage());

            } catch (SQLException exception) {
                showError("修改部門失敗", exception.getMessage());
                exception.printStackTrace();
            }
        });
    }

    private void changeDepartmentStatus(Department department) {
        boolean newStatus = !department.isActive();
        String action = newStatus ? "啟用" : "停用";

        Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION);
        confirmation.setTitle("確認" + action + "部門");
        confirmation.setHeaderText(
                "確定要" + action + "「"
                        + department.getName() + "」嗎？"
        );
        confirmation.setContentText(
                newStatus
                        ? "啟用後，可在新增使用者時選擇此部門。"
                        : "停用後，新增使用者時將不能選擇此部門。"
        );

        boolean confirmed = confirmation.showAndWait()
                .filter(ButtonType.OK::equals)
                .isPresent();

        if (!confirmed) {
            return;
        }

        try {
            departmentService.changeDepartmentActiveStatus(
                    currentUser,
                    department,
                    newStatus
            );

            loadDepartments();
            statusLabel.setText(
                    "部門「" + department.getName()
                            + "」已" + action
            );

        } catch (DepartmentManagementException exception) {
            showWarning(exception.getMessage());

        } catch (SQLException exception) {
            showError("更新部門狀態失敗", exception.getMessage());
            exception.printStackTrace();
        }
    }

    @FXML
    private void onDepartmentButtonClick() {
        loadDepartments();
        loadPositions();
    }

    @FXML
    private void onAddDepartmentButtonClick() {
        String code =
                departmentCodeField.getText();

        String name =
                departmentNameField.getText();

        try {
            departmentService.createDepartment(
                    currentUser,
                    code,
                    name
            );

            departmentCodeField.clear();
            departmentNameField.clear();

            loadDepartments();

            statusLabel.setText(
                    "部門新增成功："
                            + code.trim().toUpperCase(Locale.ROOT)
                            + " - "
                            + name.trim()
            );

            departmentCodeField.requestFocus();

        } catch (DepartmentManagementException exception) {
            showWarning(exception.getMessage());

        } catch (SQLException exception) {
            if (exception.getErrorCode() == 1062) {
                showWarning(
                        "此部門代碼已經存在"
                );
            } else {
                showError(
                        "新增部門失敗",
                        exception.getMessage()
                );

                exception.printStackTrace();
            }
        }
    }

    private void loadDepartments(){
        try{
            List<Department> departments =
                    departmentRepository.findAll();

            departmentTable.getItems().setAll(departments);
            statusLabel.setText(
                    "共載入" + departments.size() + "筆部門資料"
            );
        } catch (Exception e) {
            statusLabel.setText("部門資料載入失敗");

            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("資料庫錯誤");
            alert.setHeaderText("無法讀取部門資料");
            alert.setContentText(e.getMessage());
            alert.showAndWait();

        }
    }

    @FXML
    private void onExitButtonClick(){
        Platform.exit();
    }

    private void showWarning(String message){
        Alert alert = new Alert(Alert.AlertType.WARNING);
        alert.setTitle("資料檢查");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    private void showError(String title, String message){
        Alert alert = new Alert(Alert.AlertType.ERROR);

        alert.setTitle("系統錯誤");
        alert.setHeaderText(title);
        alert.setContentText(message);
        alert.showAndWait();
    }

    @FXML
    private void onUserManagementButtonClick() {
        if (!UserSession.isAdmin()) {
            showWarning("只有系統管理員可以使用此功能");
            return;
        }

        try {
            FXMLLoader loader = new FXMLLoader(
                    HelloController.class.getResource(
                            "/com/company/erp/purchaseerp/user-management-view.fxml"
                    )
            );

            Parent userManagementRoot = loader.load();

            Scene scene =
                    userManagementButton.getScene();

            scene.setRoot(userManagementRoot);

            Stage stage =
                    (Stage) scene.getWindow();

            stage.setResizable(true);
            stage.setTitle("請採管理系統－使用者管理");

        } catch (IOException exception) {
            showError(
                    "無法開啟使用者管理",
                    exception.getMessage()
            );

            exception.printStackTrace();
        }
    }

    @FXML
    private void onPurchaseRequestButtonClick() {
        if (!currentUser.hasRole("REQUESTER")
                && !currentUser.isAdmin()) {
            showWarning("你沒有建立請購單的權限");
            return;
        }

        try {
            FXMLLoader loader = new FXMLLoader(
                    HelloController.class.getResource(
                            "/com/company/erp/purchaseerp/purchase-request-form-view.fxml"
                    )
            );

            Parent purchaseRequestRoot = loader.load();
            Scene scene = purchaseRequestButton.getScene();
            scene.setRoot(purchaseRequestRoot);

            Stage stage = (Stage) scene.getWindow();
            stage.setTitle("請採管理系統－新增請購單");

        } catch (IOException exception) {
            showError(
                    "無法開啟新增請購單畫面",
                    exception.getMessage()
            );
            exception.printStackTrace();
        }
    }

    @FXML
    private void onPurchaseRequestListButtonClick() {
        try {
            Parent root = new FXMLLoader(HelloController.class.getResource(
                    "/com/company/erp/purchaseerp/purchase-request-list-view.fxml")).load();
            Scene scene = logoutButton.getScene(); scene.setRoot(root);
            ((Stage) scene.getWindow()).setTitle("請採管理系統－請購單清單");
        } catch (IOException exception) {
            showError("無法開啟請購單清單", exception.getMessage());
            exception.printStackTrace();
        }
    }

    @FXML
    private void onCatalogManagementButtonClick() {
        try {
            FXMLLoader loader = new FXMLLoader(
                    HelloController.class.getResource(
                            "/com/company/erp/purchaseerp/catalog-management-view.fxml"
                    )
            );

            Parent root = loader.load();
            Scene scene = logoutButton.getScene();
            scene.setRoot(root);

            Stage stage = (Stage) scene.getWindow();
            stage.setTitle("請採管理系統－品項主檔");

        } catch (IOException exception) {
            showError("無法開啟品項主檔", exception.getMessage());
            exception.printStackTrace();
        }
    }

    @FXML
    private void onSupplierManagementButtonClick() {
        try {
            FXMLLoader loader = new FXMLLoader(
                    HelloController.class.getResource(
                            "/com/company/erp/purchaseerp/supplier-management-view.fxml"
                    )
            );
            Parent root = loader.load();
            Scene scene = logoutButton.getScene();
            scene.setRoot(root);
            ((Stage) scene.getWindow()).setTitle("請採管理系統－供應商主檔");
        } catch (IOException exception) {
            showError("無法開啟供應商主檔", exception.getMessage());
            exception.printStackTrace();
        }
    }

    @FXML
    private void onCatalogReferenceButtonClick() {
        if (!currentUser.isAdmin() && !currentUser.hasRole("PURCHASER")) {
            showWarning("只有系統管理員或採購人員可以維護商品分類與單位");
            return;
        }
        try {
            Parent root = new FXMLLoader(
                    HelloController.class.getResource(
                            "/com/company/erp/purchaseerp/catalog-reference-view.fxml"
                    )
            ).load();
            Scene scene = logoutButton.getScene();
            scene.setRoot(root);
            ((Stage) scene.getWindow()).setTitle("請採管理系統－商品分類與單位主檔");
        } catch (IOException exception) {
            showError("無法開啟商品分類與單位主檔", exception.getMessage());
            exception.printStackTrace();
        }
    }

    @FXML
    private void onLogoutButtonClick() {
        Alert confirmation = new Alert(
                Alert.AlertType.CONFIRMATION
        );

        confirmation.setTitle("登出確認");
        confirmation.setHeaderText(null);
        confirmation.setContentText(
                "確定要登出目前帳號嗎？"
        );

        boolean confirmed =
                confirmation.showAndWait()
                        .filter(buttonType ->
                                buttonType == ButtonType.OK
                        )
                        .isPresent();

        if (!confirmed) {
            return;
        }

        UserSession.logout();
        showLoginView();
    }

    private void showLoginView() {
        try {
            FXMLLoader loader = new FXMLLoader(
                    HelloController.class.getResource(
                            "/com/company/erp/purchaseerp/login-view.fxml"
                    )
            );

            Parent loginRoot = loader.load();

            Scene scene = logoutButton.getScene();
            scene.setRoot(loginRoot);

            Stage stage = (Stage) scene.getWindow();
            stage.setTitle("請採管理系統－登入");
            WindowManager.showLoginWindow(stage);

        } catch (IOException exception) {
            showError(
                    "無法返回登入畫面",
                    exception.getMessage()
            );

            exception.printStackTrace();
        }
    }


}
