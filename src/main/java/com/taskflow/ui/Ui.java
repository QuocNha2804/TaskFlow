package com.taskflow.ui;
import com.taskflow.MainApp;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.geometry.Insets;
import javafx.stage.*;
import java.util.function.*;
import org.controlsfx.control.Notifications;

public final class Ui {
    private Ui() {}
    public static Label title(String text) { Label l=new Label(text); l.getStyleClass().add("page-title"); return l; }
    public static Label muted(String text) { Label l=new Label(text); l.getStyleClass().add("muted"); l.setWrapText(true); return l; }
    public static Button button(String text,Runnable action) { Button b=new Button(text); b.setOnAction(e->safe(action)); return b; }
    public static void safe(Runnable action) { try { action.run(); } catch(Exception e) { org.slf4j.LoggerFactory.getLogger(Ui.class).error("Thao tác thất bại",e); Alert a=new Alert(Alert.AlertType.ERROR,e.getMessage()==null?"Thao tác thất bại":e.getMessage(),ButtonType.OK); a.initOwner(MainApp.app.stage); a.setHeaderText("Không thể thực hiện"); a.showAndWait(); } }
    public static void toast(String message) { Notifications.create().owner(MainApp.app.stage).title("TaskFlow").text(message).hideAfter(javafx.util.Duration.seconds(3)).showInformation(); }
    public static boolean confirm(String text) { Alert a=new Alert(Alert.AlertType.CONFIRMATION,text,ButtonType.YES,ButtonType.NO); a.initOwner(MainApp.app.stage); a.setHeaderText("Xác nhận"); return a.showAndWait().orElse(ButtonType.NO)==ButtonType.YES; }
    public static String input(String title,String current) { TextInputDialog d=new TextInputDialog(current); d.initOwner(MainApp.app.stage); d.setTitle(title); d.setHeaderText(title); return d.showAndWait().orElse(null); }
    public static VBox page(String title,Node... nodes) { VBox box=new VBox(18); box.setPadding(new Insets(26)); box.getChildren().add(title(title)); box.getChildren().addAll(nodes); return box; }
    public static VBox field(String label,Node input) { return new VBox(6,new Label(label),input); }
    public static HBox row(Node... nodes) { HBox h=new HBox(12,nodes); h.setAlignment(javafx.geometry.Pos.CENTER_LEFT); return h; }
    public static ScrollPane scroll(Node node) { ScrollPane s=new ScrollPane(node); s.setFitToWidth(true); return s; }
    public static Stage modal(String title,Parent content) {
        Stage stage=new Stage(); stage.initOwner(MainApp.app.stage); stage.initModality(Modality.WINDOW_MODAL); stage.setTitle(title);
        Scene scene=new Scene(content); ThemeManager.apply(scene,MainApp.app.settings.dark()); stage.setScene(scene);
        scene.getAccelerators().put(new javafx.scene.input.KeyCodeCombination(javafx.scene.input.KeyCode.ESCAPE),stage::close);
        return stage;
    }
    public static FileChooser files(String description,String pattern) { FileChooser fc=new FileChooser(); fc.getExtensionFilters().add(new FileChooser.ExtensionFilter(description,pattern)); return fc; }
}
