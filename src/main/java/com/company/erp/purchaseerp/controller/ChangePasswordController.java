package com.company.erp.purchaseerp.controller;

import com.company.erp.purchaseerp.WindowManager;
import com.company.erp.purchaseerp.model.User;
import com.company.erp.purchaseerp.service.PasswordService;
import com.company.erp.purchaseerp.service.PasswordValidationException;
import com.company.erp.purchaseerp.session.UserSession;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.stage.Stage;

import java.io.IOException;
import java.sql.SQLException;

public class ChangePasswordController {

    @FXML
    private Label descriptionLabel;

    @FXML
    private PasswordField currentPasswordField;

    @FXML
    private PasswordField newPasswordField;

    @FXML
    private PasswordField confirmPasswordField;

    @FXML
    private Label messageLabel;

    private final PasswordService passwordService =
            new PasswordService();

    private User currentUser;

    @FXML
    private void initialize() {
        currentUser = UserSession.requireCurrentUser();

        if (currentUser.isMustChangePassword()) {
            descriptionLabel.setText(
                    "你目前使用的是臨時密碼，必須設定新密碼後才能進入系統。"
            );
        } else {
            descriptionLabel.setText(
                    "請輸入目前密碼，並設定新的登入密碼。"
            );
        }

        currentPasswordField.requestFocus();
    }

    @FXML
    private void onSavePasswordButtonClick() {
        messageLabel.setText("");

        try {
            passwordService.changeOwnPassword(
                    currentUser,
                    currentPasswordField.getText(),
                    newPasswordField.getText(),
                    confirmPasswordField.getText()
            );

            clearPasswordFields();

            Alert alert = new Alert(
                    Alert.AlertType.INFORMATION
            );

            alert.setTitle("密碼修改完成");
            alert.setHeaderText(null);
            alert.setContentText(
                    "密碼修改成功，請使用新密碼重新登入。"
            );
            alert.showAndWait();

            UserSession.logout();
            showLoginView();

        } catch (PasswordValidationException exception) {
            messageLabel.setText(exception.getMessage());
            clearNewPasswordFields();

        } catch (SQLException exception) {
            messageLabel.setText(
                    "目前無法修改密碼，請稍後再試"
            );
            exception.printStackTrace();
        }
    }

    @FXML
    private void onCancelButtonClick() {
        UserSession.logout();
        showLoginView();
    }

    private void clearPasswordFields() {
        currentPasswordField.clear();
        clearNewPasswordFields();
    }

    private void clearNewPasswordFields() {
        newPasswordField.clear();
        confirmPasswordField.clear();
        newPasswordField.requestFocus();
    }

    private void showLoginView() {
        try {
            FXMLLoader loader = new FXMLLoader(
                    ChangePasswordController.class.getResource(
                            "/com/company/erp/purchaseerp/login-view.fxml"
                    )
            );

            Parent loginRoot = loader.load();
            Scene scene = currentPasswordField.getScene();
            scene.setRoot(loginRoot);

            Stage stage = (Stage) scene.getWindow();
            stage.setTitle("請採管理系統－登入");
            WindowManager.showLoginWindow(stage);

        } catch (IOException exception) {
            throw new IllegalStateException(
                    "無法返回登入畫面",
                    exception
            );
        }
    }
}
