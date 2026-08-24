package com.company.erp.purchaseerp.controller;

import com.company.erp.purchaseerp.WindowManager;
import com.company.erp.purchaseerp.model.User;
import com.company.erp.purchaseerp.service.AuthenticationException;
import com.company.erp.purchaseerp.service.AuthenticationService;
import com.company.erp.purchaseerp.session.UserSession;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

import java.io.IOException;
import java.sql.SQLException;

public class LoginController {

    @FXML
    private TextField usernameField;

    @FXML
    private PasswordField passwordField;

    @FXML
    private Label messageLabel;

    private final AuthenticationService authenticationService =
            new AuthenticationService();

    @FXML
    private void initialize(){
        usernameField.requestFocus();
    }

    @FXML
    private void onLoginButtonClick(){
        messageLabel.setText("");

        String username = usernameField.getText();
        String password = passwordField.getText();

        try{
            User user = authenticationService.authenticate(
                    username,
                    password
            );

            UserSession.login(user);

            if (user.isMustChangePassword()) {
                showChangePasswordView();
            } else {
                showMainView();
            }


        } catch (AuthenticationException e) {
            messageLabel.setText(e.getMessage());
            passwordField.clear();
            passwordField.requestFocus();

        } catch (SQLException e){
            messageLabel.setText(
                    "目前無法連接資料庫,請聯絡系統管理員"
            );

            e.printStackTrace();
        } catch (IllegalStateException e) {
            messageLabel.setText(e.getMessage());
            e.printStackTrace();
        }

    }

    private void showMainView(){
        try{
            FXMLLoader loader = new FXMLLoader(
                    LoginController.class.getResource(
                            "/com/company/erp/purchaseerp/system-selector-view.fxml"
                    )
            );

            Parent mainRoot = loader.load();

            Scene scene = usernameField.getScene();
            scene.setRoot(mainRoot);

            Stage stage = (Stage)scene.getWindow();
            stage.setTitle("公司系統入口");
            WindowManager.showWorkspaceWindow(stage);

        } catch (IOException e) {
            UserSession.logout();

            messageLabel.setText(
                    "無法開啟系統主畫面"
            );

            e.printStackTrace();
        }
    }
    private void showChangePasswordView() {
        try {
            FXMLLoader loader = new FXMLLoader(
                    LoginController.class.getResource(
                            "/com/company/erp/purchaseerp/change-password-view.fxml"
                    )
            );

            Parent changePasswordRoot = loader.load();

            Scene scene = usernameField.getScene();
            scene.setRoot(changePasswordRoot);

            Stage stage = (Stage) scene.getWindow();
            stage.setTitle("請採管理系統－修改密碼");
            WindowManager.showWorkspaceWindow(stage);

        } catch (IOException exception) {
            UserSession.logout();

            messageLabel.setText(
                    "無法開啟修改密碼畫面"
            );

            exception.printStackTrace();
        }
    }
}
