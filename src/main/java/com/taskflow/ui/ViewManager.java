package com.taskflow.ui;

import com.taskflow.exception.AppException;
import javafx.animation.FadeTransition;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.io.IOException;

public final class ViewManager {

    private final Stage stage;

    public ViewManager(Stage stage) {
        this.stage = stage;
    }

    public static Parent load(String path) {
        try {
            return FXMLLoader.load(ViewManager.class.getResource("/fxml/" + path + ".fxml"));
        } catch (IOException e) {
            throw new AppException("Không thể mở giao diện " + path, e);
        }
    }

    public void show(String path) {
        stage.getScene().setRoot(load(path));
    }

    public static void animate(Node node) {
        FadeTransition fade = new FadeTransition(Duration.millis(160), node);
        fade.setFromValue(0.3);
        fade.setToValue(1.0);
        fade.play();
    }
}
