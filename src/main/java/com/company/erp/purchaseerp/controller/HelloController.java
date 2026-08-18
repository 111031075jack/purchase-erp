package com.company.erp.purchaseerp;

import com.company.erp.purchaseerp.model.Department;
import com.company.erp.purchaseerp.repository.DepartmentRepository;
import javafx.application.Platform;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.fxml.FXML;
import javafx.scene.control.*;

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
    private Label statusLabel;

    @FXML
    private TextField departmentCodeField;

    @FXML
    private TextField departmentNameField;

    private final DepartmentRepository departmentRepository =
            new DepartmentRepository();

    @FXML
    private void initialize(){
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

        loadDepartments();

    }

    @FXML
    private void onDepartmentButtonClick() {
        loadDepartments();
    }

    @FXML
    private void onAddDepartmentButtonClick(){
        String code = departmentCodeField
                .getText()
                .trim()
                .toUpperCase(Locale.ROOT);

        String name = departmentNameField
                .getText()
                .trim();

        if(code.isBlank()){
            showWarning("請輸入部門代碼");
            departmentCodeField.requestFocus();
            return;
        }

        if(code.length() > 20){
            showWarning("部門代碼最多只能輸入 20 個字元");
            departmentCodeField.requestFocus();
            return;
        }

        if (name.isBlank()) {
            showWarning("請輸入部門名稱");
            departmentNameField.requestFocus();
            return;
        }

        if (name.length() > 100) {
            showWarning("部門名稱最多只能輸入 100 個字元");
            departmentNameField.requestFocus();
            return;
        }

        try{
            departmentRepository.insert(code, name);

            departmentCodeField.clear();
            departmentNameField.clear();

            loadDepartments();
            statusLabel.setText("部門新增成功：" + code + " - " + name);
            departmentCodeField.requestFocus();

        } catch (SQLException e) {
            if(e.getErrorCode() == 1062){
                showWarning("部門代碼「" + code + "」已經存在");
            } else {
                showError("新增部門失敗", e.getMessage());
                e.printStackTrace();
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

}
