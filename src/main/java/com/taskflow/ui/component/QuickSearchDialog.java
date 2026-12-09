package com.taskflow.ui.component;

import com.taskflow.MainApp;
import com.taskflow.controller.MainLayoutController;
import com.taskflow.controller.TaskDialogController;
import com.taskflow.model.Project;
import com.taskflow.model.Task;
import com.taskflow.ui.Ui;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import org.kordamp.ikonli.feather.Feather;

import java.util.Locale;

public final class QuickSearchDialog {

    private QuickSearchDialog() {}

    public static void open() {
        MainApp app = MainApp.app;

        TextField query = new TextField();
        query.setPromptText("Nhập tên task hoặc project để mở nhanh…");
        HBox searchRow = Ui.row(Ui.icon(Feather.SEARCH, 16), query);
        searchRow.getStyleClass().add("filter-bar");
        HBox.setHgrow(query, javafx.scene.layout.Priority.ALWAYS);
        query.setStyle("-fx-background-color: transparent; -fx-border-color: transparent;");

        ListView<Object> results = new ListView<>();
        results.setPrefSize(660, 400);
        results.setPlaceholder(Ui.muted("Không tìm thấy project hoặc công việc phù hợp."));
        results.setCellFactory(view -> new ListCell<>() {
            @Override
            protected void updateItem(Object item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setGraphic(null);
                    return;
                }
                if (item instanceof Project project) {
                    StackPane iconBox = new StackPane(new Label(project.icon()));
                    iconBox.setMinSize(28, 28);
                    iconBox.setMaxSize(28, 28);
                    iconBox.setStyle("-fx-background-color: " + project.color() + "22; -fx-background-radius: 8;");
                    Label name = new Label(project.name());
                    name.setStyle("-fx-font-weight: bold;");
                    Label kind = new Label("PROJECT");
                    kind.getStyleClass().add("status-pill");
                    HBox row = new HBox(10, iconBox, name, Ui.spacer(), kind);
                    row.setAlignment(Pos.CENTER_LEFT);
                    row.setPadding(new Insets(4, 6, 4, 6));
                    setGraphic(row);
                } else if (item instanceof Task task) {
                    Label title = new Label(task.title());
                    title.setStyle("-fx-font-weight: bold;");
                    Label meta = Ui.muted(task.projectName() + " · " + task.columnName());
                    Label badge = new Label(task.priority().name());
                    badge.getStyleClass().addAll("badge", task.priority().name().toLowerCase(Locale.ROOT));
                    VBox textCol = new VBox(2, title, meta);
                    HBox row = new HBox(10, badge, textCol, Ui.spacer());
                    row.setAlignment(Pos.CENTER_LEFT);
                    row.setPadding(new Insets(4, 6, 4, 6));
                    setGraphic(row);
                }
                setText(null);
            }
        });

        var tasks = app.tasks.list();
        var projects = app.projects.list();

        Runnable search = () -> {
            String q = query.getText().toLowerCase(Locale.ROOT);
            results.getItems().clear();
            results.getItems().addAll(
                projects.stream().filter(p -> p.name().toLowerCase(Locale.ROOT).contains(q)).toList()
            );
            results.getItems().addAll(
                tasks.stream().filter(t -> t.title().toLowerCase(Locale.ROOT).contains(q)).limit(50).toList()
            );
            if (!results.getItems().isEmpty()) {
                results.getSelectionModel().selectFirst();
            }
        };
        query.textProperty().addListener((o, oldVal, newVal) -> search.run());
        search.run();

        VBox box = Ui.page("Tìm kiếm nhanh", searchRow, results);
        Stage stage = Ui.modal("Tìm kiếm · Ctrl+K", box);

        Runnable openSelected = () -> {
            Object item = results.getSelectionModel().getSelectedItem();
            if (item == null) {
                return;
            }
            stage.close();
            if (item instanceof Task task) {
                TaskDialogController.open(task.id(), task.projectId(), null, null);
            } else if (item instanceof Project project) {
                MainLayoutController.current.selectedProject = project.id();
                MainLayoutController.current.navigate("board");
            }
        };

        results.setOnMouseClicked(e -> {
            if (e.getClickCount() == 2) {
                openSelected.run();
            }
        });
        results.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.ENTER) {
                openSelected.run();
            }
        });
        query.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.ENTER) {
                openSelected.run();
            } else if (e.getCode() == KeyCode.DOWN) {
                results.requestFocus();
            }
        });

        stage.show();
        query.requestFocus();
    }
}
