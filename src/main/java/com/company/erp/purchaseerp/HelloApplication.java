package com.company.erp.purchaseerp.controller;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;

public class HelloApplication extends Application {

    @Override
    public void start(Stage stage) throws IOException {
        FXMLLoader fxmlLoader = new FXMLLoader(
                HelloApplication.class.getResource(
                        "login-view.fxml"
                )
        );

        Scene scene = new Scene(
                fxmlLoader.load(),
                520,
                520
        );

        scene.getStylesheets().add(
                HelloApplication.class
                        .getResource("styles.css")
                        .toExternalForm()
        );

        stage.setTitle("請採管理系統－登入");
        stage.setScene(scene);
        stage.setResizable(false);
        stage.show();
    }
}