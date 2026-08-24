package com.company.erp.purchaseerp.controller;

import com.company.erp.purchaseerp.WindowManager;
import com.company.erp.purchaseerp.model.User;
import com.company.erp.purchaseerp.session.UserSession;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.stage.Stage;

import java.io.IOException;
import java.util.stream.Collectors;

public class SystemSelectorController {
    @FXML private Label welcomeLabel;
    @FXML private Label accountInfoLabel;
    @FXML private Label messageLabel;

    @FXML
    private void initialize() {
        User user = UserSession.requireCurrentUser();
        String roles = user.getRoles().stream().sorted().collect(Collectors.joining("、"));
        welcomeLabel.setText(user.getDisplayName() + "，請選擇要使用的系統");
        accountInfoLabel.setText(user.getDepartmentName() + "／" + user.getPositionName()
                + "　帳號：" + user.getUsername() + "　角色：" + roles);
    }

    @FXML
    private void onPurchaseSystemClick() {
        navigate("dashboard-view.fxml", "請採管理系統", true);
    }

    @FXML
    private void onLogoutClick() {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION,
                "確定要登出目前帳號嗎？", ButtonType.OK, ButtonType.CANCEL);
        alert.setTitle("登出確認");
        alert.setHeaderText(null);
        if (alert.showAndWait().filter(ButtonType.OK::equals).isEmpty()) return;

        UserSession.logout();
        navigate("login-view.fxml", "請採管理系統－登入", false);
    }

    @FXML
    private void onExitClick() {
        Platform.exit();
    }

    private void navigate(String fileName, String title, boolean workspaceWindow) {
        try {
            Parent root = new FXMLLoader(getClass().getResource(
                    "/com/company/erp/purchaseerp/" + fileName)).load();
            Scene scene = welcomeLabel.getScene();
            scene.setRoot(root);
            Stage stage = (Stage) scene.getWindow();
            stage.setTitle(title);
            if (workspaceWindow) WindowManager.showWorkspaceWindow(stage);
            else WindowManager.showLoginWindow(stage);
        } catch (IOException e) {
            messageLabel.setText("無法開啟指定畫面");
            e.printStackTrace();
        }
    }
}
