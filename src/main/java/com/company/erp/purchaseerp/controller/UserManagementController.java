package com.company.erp.purchaseerp.controller;

import com.company.erp.purchaseerp.model.Department;
import com.company.erp.purchaseerp.model.Position;
import com.company.erp.purchaseerp.model.Role;
import com.company.erp.purchaseerp.model.User;
import com.company.erp.purchaseerp.repository.DepartmentRepository;
import com.company.erp.purchaseerp.repository.PositionRepository;
import com.company.erp.purchaseerp.repository.RoleRepository;
import com.company.erp.purchaseerp.service.UserManagementException;
import com.company.erp.purchaseerp.service.UserManagementService;
import com.company.erp.purchaseerp.service.PasswordService;
import com.company.erp.purchaseerp.service.PasswordValidationException;
import com.company.erp.purchaseerp.session.UserSession;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.Dialog;
import javafx.geometry.Insets;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.util.StringConverter;

import java.io.IOException;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

public class UserManagementController {

    // =========================================================
    // 新增使用者表單
    // =========================================================

    @FXML
    private TextField usernameField;

    @FXML
    private TextField displayNameField;

    @FXML
    private ComboBox<Department> departmentComboBox;

    @FXML
    private ComboBox<Position> positionComboBox;

    @FXML
    private VBox roleCheckBoxContainer;

    @FXML
    private PasswordField temporaryPasswordField;

    @FXML
    private PasswordField confirmPasswordField;

    @FXML
    private Label messageLabel;

    // =========================================================
    // 使用者清單
    // =========================================================

    @FXML
    private TableView<User> userTable;

    @FXML
    private TableColumn<User, String> usernameColumn;

    @FXML
    private TableColumn<User, String> displayNameColumn;

    @FXML
    private TableColumn<User, String> departmentColumn;

    @FXML
    private TableColumn<User, String> positionColumn;

    @FXML
    private TableColumn<User, String> rolesColumn;

    @FXML
    private TableColumn<User, String> activeColumn;

    @FXML
    private TableColumn<User, Void> actionColumn;

    @FXML
    private TextField userSearchField;

    @FXML
    private ComboBox<Department> departmentFilterComboBox;

    @FXML
    private ComboBox<Position> positionFilterComboBox;

    @FXML
    private ComboBox<Role> roleFilterComboBox;

    @FXML
    private ComboBox<String> statusFilterComboBox;

    @FXML
    private Label resultCountLabel;

    // =========================================================
    // Repository 與 Service
    // =========================================================

    private final DepartmentRepository departmentRepository =
            new DepartmentRepository();

    private final PositionRepository positionRepository =
            new PositionRepository();

    private final RoleRepository roleRepository =
            new RoleRepository();

    private final UserManagementService userManagementService =
            new UserManagementService();

    private final PasswordService passwordService =
            new PasswordService();

    private final ObservableList<User> allUsers =
            FXCollections.observableArrayList();

    private final FilteredList<User> filteredUsers =
            new FilteredList<>(allUsers, user -> true);

    /*
     * CheckBox 對應到哪一個 Role。
     *
     * 例如：
     * REQUESTER 的核取方塊 -> REQUESTER Role
     */
    private final Map<CheckBox, Role> roleCheckBoxes =
            new HashMap<>();

    private User administrator;

    // =========================================================
    // 畫面初始化
    // =========================================================

    @FXML
    private void initialize() {
        administrator = UserSession.requireCurrentUser();

        if (!administrator.isAdmin()) {
            showError("只有系統管理員可以使用此功能");
            disableManagementFunctions();
            return;
        }

        configureDepartmentComboBox();
        configurePositionComboBox();
        configureUserTable();
        configureUserFilters();

        loadFormOptions();
        loadUsers();

        usernameField.requestFocus();
    }

    /**
     * 如果不是管理員，就停用管理功能。
     */
    private void disableManagementFunctions() {
        usernameField.setDisable(true);
        displayNameField.setDisable(true);
        departmentComboBox.setDisable(true);
        positionComboBox.setDisable(true);
        roleCheckBoxContainer.setDisable(true);
        temporaryPasswordField.setDisable(true);
        confirmPasswordField.setDisable(true);
        userTable.setDisable(true);
    }

    // =========================================================
    // 下拉選單設定
    // =========================================================

    private void configureDepartmentComboBox() {
        departmentComboBox.setConverter(
                new StringConverter<>() {

                    @Override
                    public String toString(Department department) {
                        if (department == null) {
                            return "";
                        }

                        return department.getCode()
                                + " - "
                                + department.getName();
                    }

                    @Override
                    public Department fromString(String text) {
                        return null;
                    }
                }
        );
    }

    private void configurePositionComboBox() {
        positionComboBox.setConverter(
                new StringConverter<>() {

                    @Override
                    public String toString(Position position) {
                        if (position == null) {
                            return "";
                        }

                        return position.getName()
                                + "（"
                                + position.getCode()
                                + "）";
                    }

                    @Override
                    public Position fromString(String text) {
                        return null;
                    }
                }
        );
    }

    // =========================================================
    // 表單選項載入
    // =========================================================

    private void loadFormOptions() {
        try {
            loadDepartments();
            loadPositions();
            loadRoles();

        } catch (SQLException exception) {
            showError("無法載入部門、職稱或角色資料");
            exception.printStackTrace();
        }
    }

    private void loadDepartments() throws SQLException {
        List<Department> departments =
                departmentRepository.findAll();

        departmentComboBox.getItems().setAll(
                departments.stream()
                        .filter(Department::isActive)
                        .toList()
        );

        departmentFilterComboBox.getItems().setAll(departments);
    }

    private void loadPositions() throws SQLException {
        List<Position> positions =
                positionRepository.findAll();

        positionComboBox.getItems().setAll(
                positions.stream()
                        .filter(Position::isActive)
                        .toList()
        );

        positionFilterComboBox.getItems().setAll(positions);
    }

    private void loadRoles() throws SQLException {
        roleCheckBoxContainer.getChildren().clear();
        roleCheckBoxes.clear();

        List<Role> roles = roleRepository.findAll();
        roleFilterComboBox.getItems().setAll(roles);

        for (Role role : roles) {
            CheckBox checkBox = new CheckBox(
                    role.getName()
                            + "（"
                            + role.getCode()
                            + "）"
            );

            roleCheckBoxes.put(checkBox, role);

            roleCheckBoxContainer
                    .getChildren()
                    .add(checkBox);
        }
    }

    // =========================================================
    // 使用者表格
    // =========================================================

    private void configureUserTable() {
        userTable.setItems(filteredUsers);

        usernameColumn.setCellValueFactory(cellData ->
                new SimpleStringProperty(
                        cellData.getValue().getUsername()
                )
        );

        displayNameColumn.setCellValueFactory(cellData ->
                new SimpleStringProperty(
                        cellData.getValue().getDisplayName()
                )
        );

        departmentColumn.setCellValueFactory(cellData ->
                new SimpleStringProperty(
                        cellData.getValue().getDepartmentName()
                )
        );

        positionColumn.setCellValueFactory(cellData ->
                new SimpleStringProperty(
                        cellData.getValue().getPositionName()
                )
        );

        rolesColumn.setCellValueFactory(cellData -> {
            String roleText = cellData.getValue()
                    .getRoles()
                    .stream()
                    .sorted()
                    .collect(Collectors.joining("、"));

            return new SimpleStringProperty(roleText);
        });

        activeColumn.setCellValueFactory(cellData ->
                new SimpleStringProperty(
                        cellData.getValue().isActive()
                                ? "啟用"
                                : "停用"
                )
        );

        configureActionColumn();
    }

    private void configureUserFilters() {
        departmentFilterComboBox.setConverter(
                departmentComboBox.getConverter()
        );

        positionFilterComboBox.setConverter(
                positionComboBox.getConverter()
        );

        roleFilterComboBox.setConverter(
                new StringConverter<>() {
                    @Override
                    public String toString(Role role) {
                        if (role == null) {
                            return "";
                        }

                        return role.getName()
                                + "（" + role.getCode() + "）";
                    }

                    @Override
                    public Role fromString(String text) {
                        return null;
                    }
                }
        );

        statusFilterComboBox.getItems().setAll(
                "全部狀態",
                "啟用",
                "停用"
        );
        statusFilterComboBox.setValue("全部狀態");

        userSearchField.textProperty().addListener(
                (observable, oldValue, newValue) ->
                        applyUserFilters()
        );

        departmentFilterComboBox.valueProperty().addListener(
                (observable, oldValue, newValue) ->
                        applyUserFilters()
        );

        positionFilterComboBox.valueProperty().addListener(
                (observable, oldValue, newValue) ->
                        applyUserFilters()
        );

        roleFilterComboBox.valueProperty().addListener(
                (observable, oldValue, newValue) ->
                        applyUserFilters()
        );

        statusFilterComboBox.valueProperty().addListener(
                (observable, oldValue, newValue) ->
                        applyUserFilters()
        );
    }

    private void applyUserFilters() {
        String keyword = userSearchField.getText() == null
                ? ""
                : userSearchField.getText()
                        .trim()
                        .toLowerCase(Locale.ROOT);

        Department department =
                departmentFilterComboBox.getValue();
        Position position = positionFilterComboBox.getValue();
        Role role = roleFilterComboBox.getValue();
        String status = statusFilterComboBox.getValue();

        filteredUsers.setPredicate(user -> {
            boolean matchesKeyword = keyword.isEmpty()
                    || user.getUsername()
                    .toLowerCase(Locale.ROOT)
                    .contains(keyword)
                    || user.getDisplayName()
                    .toLowerCase(Locale.ROOT)
                    .contains(keyword);

            boolean matchesDepartment = department == null
                    || user.getDepartmentId() == department.getId();

            boolean matchesPosition = position == null
                    || user.getPositionId() == position.getId();

            boolean matchesRole = role == null
                    || user.getRoles().contains(role.getCode());

            boolean matchesStatus = status == null
                    || "全部狀態".equals(status)
                    || ("啟用".equals(status) && user.isActive())
                    || ("停用".equals(status) && !user.isActive());

            return matchesKeyword
                    && matchesDepartment
                    && matchesPosition
                    && matchesRole
                    && matchesStatus;
        });

        resultCountLabel.setText(
                "顯示 " + filteredUsers.size()
                        + " / " + allUsers.size() + " 筆"
        );
    }

    @FXML
    private void onClearUserFilters() {
        userSearchField.clear();
        departmentFilterComboBox.getSelectionModel()
                .clearSelection();
        positionFilterComboBox.getSelectionModel()
                .clearSelection();
        roleFilterComboBox.getSelectionModel()
                .clearSelection();
        statusFilterComboBox.setValue("全部狀態");
        applyUserFilters();
    }

    private void configureActionColumn() {
        actionColumn.setCellFactory(column ->
                new TableCell<>() {
                    private final Button activeButton =
                            new Button();

                    private final Button resetPasswordButton =
                            new Button("重設密碼");

                    private final Button editButton =
                            new Button("修改資料");

                    private final HBox buttonContainer =
                            new HBox(
                                    8,
                                    editButton,
                                    resetPasswordButton,
                                    activeButton
                            );

                    {
                        editButton.setOnAction(event -> {
                            User targetUser = getTableView()
                                    .getItems()
                                    .get(getIndex());

                            showEditUserDialog(targetUser);
                        });

                        activeButton.setOnAction(event -> {
                            User targetUser = getTableView()
                                    .getItems()
                                    .get(getIndex());

                            onChangeActiveStatus(targetUser);
                        });

                        resetPasswordButton.setOnAction(event -> {
                            User targetUser = getTableView()
                                    .getItems()
                                    .get(getIndex());

                            showResetPasswordDialog(targetUser);
                        });
                    }

                    @Override
                    protected void updateItem(
                            Void item,
                            boolean empty
                    ) {
                        super.updateItem(item, empty);

                        if (empty || getIndex() >= getTableView()
                                .getItems().size()) {
                            setGraphic(null);
                            return;
                        }

                        User user = getTableView()
                                .getItems()
                                .get(getIndex());

                        if (user.isActive()) {
                            activeButton.setText("停用");
                            activeButton.setStyle(
                                    "-fx-text-fill: #b91c1c;"
                            );
                        } else {
                            activeButton.setText("啟用");
                            activeButton.setStyle(
                                    "-fx-text-fill: #15803d;"
                            );
                        }

                        boolean isCurrentUser =
                                administrator.getId() == user.getId();

                        activeButton.setDisable(
                                isCurrentUser && user.isActive()
                        );

                        resetPasswordButton.setDisable(isCurrentUser);

                        setGraphic(buttonContainer);
                    }
                }
        );
    }

    private void showEditUserDialog(User targetUser) {
        try {
            TextField accountField = new TextField(
                    targetUser.getUsername()
            );
            accountField.setDisable(true);

            TextField nameField = new TextField(
                    targetUser.getDisplayName()
            );

            ComboBox<Department> departmentBox = new ComboBox<>();
            departmentBox.setMaxWidth(Double.MAX_VALUE);
            departmentBox.setConverter(departmentComboBox.getConverter());
            departmentBox.getItems().setAll(
                    departmentRepository.findAll()
                            .stream()
                            .filter(Department::isActive)
                            .toList()
            );
            departmentBox.getItems().stream()
                    .filter(department ->
                            department.getId()
                                    == targetUser.getDepartmentId()
                    )
                    .findFirst()
                    .ifPresent(departmentBox::setValue);

            ComboBox<Position> positionBox = new ComboBox<>();
            positionBox.setMaxWidth(Double.MAX_VALUE);
            positionBox.setConverter(positionComboBox.getConverter());
            positionBox.getItems().setAll(
                    positionRepository.findAll()
                            .stream()
                            .filter(Position::isActive)
                            .toList()
            );
            positionBox.getItems().stream()
                    .filter(position ->
                            position.getId()
                                    == targetUser.getPositionId()
                    )
                    .findFirst()
                    .ifPresent(positionBox::setValue);

            VBox roleBox = new VBox(8);
            Map<CheckBox, Role> editRoleCheckBoxes =
                    new HashMap<>();

            for (Role role : roleRepository.findAll()) {
                CheckBox checkBox = new CheckBox(
                        role.getName() + "（" + role.getCode() + "）"
                );
                checkBox.setSelected(
                        targetUser.getRoles().contains(role.getCode())
                );

                editRoleCheckBoxes.put(checkBox, role);
                roleBox.getChildren().add(checkBox);
            }

            GridPane form = new GridPane();
            form.setHgap(12);
            form.setVgap(12);
            form.setPadding(new Insets(10));
            form.add(new Label("登入帳號"), 0, 0);
            form.add(accountField, 1, 0);
            form.add(new Label("使用者名稱"), 0, 1);
            form.add(nameField, 1, 1);
            form.add(new Label("所屬部門"), 0, 2);
            form.add(departmentBox, 1, 2);
            form.add(new Label("職稱"), 0, 3);
            form.add(positionBox, 1, 3);
            form.add(new Label("角色"), 0, 4);
            form.add(roleBox, 1, 4);

            ButtonType saveButtonType = new ButtonType(
                    "儲存修改",
                    ButtonBar.ButtonData.OK_DONE
            );

            Dialog<ButtonType> dialog = new Dialog<>();
            dialog.initOwner(userTable.getScene().getWindow());
            dialog.setTitle("修改使用者資料");
            dialog.setHeaderText(
                    "修改帳號「" + targetUser.getUsername() + "」"
            );
            dialog.getDialogPane().setContent(form);
            dialog.getDialogPane().getButtonTypes().addAll(
                    saveButtonType,
                    ButtonType.CANCEL
            );

            boolean confirmed = dialog.showAndWait()
                    .filter(saveButtonType::equals)
                    .isPresent();

            if (!confirmed) {
                return;
            }

            Department selectedDepartment = departmentBox.getValue();
            Position selectedPosition = positionBox.getValue();

            Set<String> selectedRoleCodes = editRoleCheckBoxes
                    .entrySet()
                    .stream()
                    .filter(entry -> entry.getKey().isSelected())
                    .map(entry -> entry.getValue().getCode())
                    .collect(Collectors.toSet());

            userManagementService.updateUser(
                    administrator,
                    targetUser,
                    nameField.getText(),
                    selectedDepartment == null
                            ? 0
                            : selectedDepartment.getId(),
                    selectedPosition == null
                            ? 0
                            : selectedPosition.getId(),
                    selectedRoleCodes
            );

            showSuccess(
                    "帳號「" + targetUser.getUsername()
                            + "」的資料已修改"
            );
            loadUsers();

        } catch (UserManagementException exception) {
            showError(exception.getMessage());

        } catch (SQLException exception) {
            showError("載入或修改使用者資料時發生資料庫錯誤");
            exception.printStackTrace();
        }
    }

    private void showResetPasswordDialog(User targetUser) {
        if (administrator.getId() == targetUser.getId()) {
            showError(
                    "管理員自己的密碼請使用主畫面的修改密碼功能"
            );
            return;
        }

        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.initOwner(userTable.getScene().getWindow());
        dialog.setTitle("重設使用者密碼");
        dialog.setHeaderText(
                "為帳號「" + targetUser.getUsername()
                        + "」設定臨時密碼"
        );

        PasswordField temporaryPasswordField =
                new PasswordField();
        temporaryPasswordField.setPromptText("至少 12 個字元");

        PasswordField confirmPasswordField =
                new PasswordField();
        confirmPasswordField.setPromptText("再次輸入臨時密碼");

        GridPane form = new GridPane();
        form.setHgap(12);
        form.setVgap(12);
        form.setPadding(new Insets(10));
        form.add(new Label("臨時密碼"), 0, 0);
        form.add(temporaryPasswordField, 1, 0);
        form.add(new Label("確認密碼"), 0, 1);
        form.add(confirmPasswordField, 1, 1);

        ButtonType resetButtonType = new ButtonType(
                "確認重設",
                ButtonBar.ButtonData.OK_DONE
        );

        dialog.getDialogPane().setContent(form);
        dialog.getDialogPane().getButtonTypes().addAll(
                resetButtonType,
                ButtonType.CANCEL
        );

        dialog.setOnShown(event ->
                temporaryPasswordField.requestFocus()
        );

        boolean confirmed = dialog.showAndWait()
                .filter(resetButtonType::equals)
                .isPresent();

        if (!confirmed) {
            return;
        }

        try {
            passwordService.resetPasswordByAdmin(
                    administrator,
                    targetUser.getId(),
                    temporaryPasswordField.getText(),
                    confirmPasswordField.getText()
            );

            showSuccess(
                    "帳號「" + targetUser.getUsername()
                            + "」的密碼已重設；下次登入必須修改密碼"
            );

            loadUsers();

        } catch (PasswordValidationException exception) {
            showError(exception.getMessage());

        } catch (SQLException exception) {
            showError("重設密碼時發生資料庫錯誤");
            exception.printStackTrace();
        }
    }

    private void onChangeActiveStatus(User targetUser) {
        boolean newActiveStatus = !targetUser.isActive();
        String actionText = newActiveStatus ? "啟用" : "停用";

        Alert confirmation = new Alert(
                Alert.AlertType.CONFIRMATION
        );

        confirmation.setTitle("確認" + actionText + "帳號");
        confirmation.setHeaderText(
                "確定要" + actionText + "帳號「"
                        + targetUser.getUsername() + "」嗎？"
        );
        confirmation.setContentText(
                newActiveStatus
                        ? "啟用後，該使用者可以重新登入系統。"
                        : "停用後，該使用者將無法登入系統。"
        );

        if (confirmation.showAndWait()
                .filter(ButtonType.OK::equals)
                .isEmpty()) {
            return;
        }

        try {
            userManagementService.changeUserActiveStatus(
                    administrator,
                    targetUser,
                    newActiveStatus
            );

            showSuccess(
                    "帳號「" + targetUser.getUsername()
                            + "」已" + actionText
            );

            loadUsers();

        } catch (UserManagementException exception) {
            showError(exception.getMessage());
        }
    }

    private void loadUsers() {
        try {
            allUsers.setAll(
                    userManagementService.findAllUsers(
                            administrator
                    )
            );

            applyUserFilters();

        } catch (UserManagementException exception) {
            showError(exception.getMessage());
            exception.printStackTrace();
        }
    }

    // =========================================================
    // 建立使用者
    // =========================================================

    @FXML
    private void onCreateUserButtonClick() {
        clearMessage();

        Department selectedDepartment =
                departmentComboBox.getValue();

        long departmentId =
                selectedDepartment == null
                        ? 0
                        : selectedDepartment.getId();

        Position selectedPosition =
                positionComboBox.getValue();

        long positionId =
                selectedPosition == null
                        ? 0
                        : selectedPosition.getId();

        Set<String> selectedRoleCodes =
                roleCheckBoxes.entrySet()
                        .stream()
                        .filter(entry ->
                                entry.getKey().isSelected()
                        )
                        .map(entry ->
                                entry.getValue().getCode()
                        )
                        .collect(Collectors.toSet());

        try {
            long newUserId =
                    userManagementService.createUser(
                            administrator,
                            usernameField.getText(),
                            displayNameField.getText(),
                            departmentId,
                            positionId,
                            selectedRoleCodes,
                            temporaryPasswordField.getText(),
                            confirmPasswordField.getText()
                    );

            String createdUsername =
                    usernameField.getText()
                            .trim()
                            .toLowerCase();

            /*
             * 先清空表單，再顯示成功訊息。
             */
            clearForm();

            showSuccess(
                    "使用者建立成功，ID："
                            + newUserId
                            + "，帳號："
                            + createdUsername
            );

            /*
             * 重新查詢資料庫，更新下方使用者表格。
             */
            loadUsers();

        } catch (UserManagementException exception) {
            showError(exception.getMessage());

        } catch (SQLException exception) {
            if (exception.getErrorCode() == 1062) {
                showError("登入帳號已經存在");
            } else {
                showError("建立使用者時發生資料庫錯誤");
                exception.printStackTrace();
            }
        }
    }

    // =========================================================
    // 返回主畫面
    // =========================================================

    @FXML
    private void onBackButtonClick() {
        showMainView();
    }

    private void showMainView() {
        try {
            FXMLLoader loader = new FXMLLoader(
                    UserManagementController.class.getResource(
                            "/com/company/erp/purchaseerp/dashboard-view.fxml"
                    )
            );

            Parent mainRoot = loader.load();

            Scene scene = usernameField.getScene();
            scene.setRoot(mainRoot);

            Stage stage = (Stage) scene.getWindow();

            stage.setResizable(true);
            stage.setTitle("請採管理系統");

        } catch (IOException exception) {
            showError("無法返回主畫面");
            exception.printStackTrace();
        }
    }

    // =========================================================
    // 表單與訊息
    // =========================================================

    private void clearForm() {
        usernameField.clear();
        displayNameField.clear();

        departmentComboBox
                .getSelectionModel()
                .clearSelection();

        positionComboBox
                .getSelectionModel()
                .clearSelection();

        temporaryPasswordField.clear();
        confirmPasswordField.clear();

        roleCheckBoxes.keySet()
                .forEach(checkBox ->
                        checkBox.setSelected(false)
                );

        usernameField.requestFocus();
    }

    private void clearMessage() {
        messageLabel.setText("");
        messageLabel.setStyle("");
    }

    private void showSuccess(String message) {
        messageLabel.setStyle(
                "-fx-text-fill: #15803d;"
        );

        messageLabel.setText(message);
    }

    private void showError(String message) {
        messageLabel.setStyle(
                "-fx-text-fill: #b91c1c;"
        );

        messageLabel.setText(message);
    }
}
