package com.taskflow.ui.component;

import com.taskflow.model.User;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;
import javafx.scene.shape.Circle;

public final class AvatarBadge extends StackPane {

    public AvatarBadge(User user) {
        this(user, 34);
    }

    public AvatarBadge(User user, int size) {
        setMinSize(size, size);
        setMaxSize(size, size);
        setPrefSize(size, size);
        getStyleClass().add("avatar");

        String color = user.avatarColor() != null && user.avatarColor().matches("#[0-9a-fA-F]{6}")
            ? user.avatarColor()
            : "#6366f1";
        setStyle(
            "-fx-background-color: " + color + ";"
            + " -fx-background-radius: 99;"
            + " -fx-border-color: rgba(255, 255, 255, 0.35);"
            + " -fx-border-width: 1.5;"
            + " -fx-border-radius: 99;"
        );

        String[] words = user.fullName().strip().split("\\s+");
        String first = words.length > 0 && !words[0].isEmpty() ? words[0].substring(0, 1) : "?";
        String second = words.length > 1 && !words[words.length - 1].isEmpty()
            ? words[words.length - 1].substring(0, 1)
            : "";

        Label initials = new Label((first + second).toUpperCase());
        int fontSize = Math.max(10, Math.round(size * 0.38f));
        initials.setStyle("-fx-text-fill: white; -fx-font-weight: bold; -fx-font-size: " + fontSize + "px;");
        getChildren().add(initials);

        if (user.avatarUrl() != null && !user.avatarUrl().isBlank()) {
            try {
                Image image = new Image(user.avatarUrl(), size, size, true, true, true);
                ImageView view = new ImageView(image);
                view.setFitWidth(size);
                view.setFitHeight(size);
                double radius = size / 2.0;
                view.setClip(new Circle(radius, radius, radius));
                getChildren().add(view);
            } catch (IllegalArgumentException ignored) {
                // Initials remain visible when the image URL is invalid.
            }
        }
    }
}
