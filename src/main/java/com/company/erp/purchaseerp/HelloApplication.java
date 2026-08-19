package com.company.erp.purchaseerp;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;

public class HelloApplication extends Application {

    @Override
    public void start(Stage stage) throws IOException {
        FXMLLoader loader = new FXMLLoader(
                HelloApplication.class.getResource(
                        "/com/company/erp/purchaseerp/login-view.fxml"
                )
        );

        Scene scene = new Scene(loader.load());

        scene.getStylesheets().add(
                HelloApplication.class.getResource(
                        "/com/company/erp/purchaseerp/styles.css"
                ).toExternalForm()
        );

        stage.setTitle("請採管理系統－登入");
        stage.setScene(scene);

        WindowManager.configureMainWindow(stage, scene);
        WindowManager.showLoginWindow(stage);

        stage.show();
    }
}
