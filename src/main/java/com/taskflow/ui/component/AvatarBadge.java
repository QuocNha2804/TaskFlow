package com.taskflow.ui.component;
import com.taskflow.model.User;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.scene.image.*;
import javafx.scene.shape.Circle;
public final class AvatarBadge extends StackPane {
    public AvatarBadge(User user) {
        setMinSize(36,36); setMaxSize(36,36); getStyleClass().add("avatar");
        String color=user.avatarColor().matches("#[0-9a-fA-F]{6}")?user.avatarColor():"#6366f1";
        setStyle("-fx-background-color: "+color+"; -fx-background-radius: 20;");
        String[] words=user.fullName().strip().split("\\s+");
        Label initials=new Label((words[0].substring(0,1)+(words.length>1?words[words.length-1].substring(0,1):"")).toUpperCase()); initials.setStyle("-fx-text-fill: white; -fx-font-weight: bold;"); getChildren().add(initials);
        if(!user.avatarUrl().isBlank()) try {
            Image img=new Image(user.avatarUrl(),36,36,true,true,true); ImageView v=new ImageView(img); v.setFitWidth(36); v.setFitHeight(36); v.setClip(new Circle(18,18,18)); getChildren().add(v);
        } catch(IllegalArgumentException ignored) { /* Initials remain visible. */ }
    }
}
