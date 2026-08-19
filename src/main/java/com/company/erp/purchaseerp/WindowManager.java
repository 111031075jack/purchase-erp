package com.company.erp.purchaseerp;

import javafx.scene.Scene;
import javafx.scene.input.KeyCode;
import javafx.stage.Stage;

public final class WindowManager {

    private WindowManager() {
    }

    public static void configureMainWindow(
            Stage stage,
            Scene scene
    ) {
        stage.setResizable(true);

        stage.setFullScreenExitHint(
                "按 F11 或 Esc 離開全螢幕"
        );

        scene.setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.F11) {
                stage.setFullScreen(!stage.isFullScreen());
                event.consume();
            }
        });
    }

    public static void showLoginWindow(Stage stage) {
        stage.setFullScreen(false);
        stage.setMaximized(false);
        stage.setResizable(true);
        stage.setMinWidth(520);
        stage.setMinHeight(520);
        stage.setWidth(520);
        stage.setHeight(520);
        stage.centerOnScreen();
    }

    public static void showWorkspaceWindow(Stage stage) {
        stage.setFullScreen(false);
        stage.setResizable(true);
        stage.setMinWidth(800);
        stage.setMinHeight(600);
        stage.centerOnScreen();
        stage.setMaximized(true);
    }
}
