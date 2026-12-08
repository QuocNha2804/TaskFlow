package com.taskflow.controller;

import com.taskflow.MainApp;
import com.taskflow.exception.AppException;
import com.taskflow.model.Project;
import com.taskflow.model.Task;
import com.taskflow.model.enums.Priority;
import com.taskflow.ui.Ui;
import com.taskflow.util.CsvUtil;
import com.taskflow.util.DateUtil;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.collections.FXCollections;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.css.PseudoClass;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.Label;
import javafx.scene.control.Menu;
import javafx.scene.control.MenuItem;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import org.kordamp.ikonli.feather.Feather;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Locale;
import java.util.function.Function;

public final class TaskTableController {

    @FXML
    private BorderPane root;

    @FXML
    public void initialize() {
        MainApp app = MainApp.app;

        TextField search = new TextField();
        search.setPromptText("Tìm công việc…");
        search.setPrefWidth(220);

        ComboBox<Project> project = new ComboBox<>();
        project.getItems().add(null);
        project.getItems().addAll(app.projects.list());
        project.setPromptText("Mọi project");

        ComboBox<Priority> priority = new ComboBox<>();
        priority.getItems().add(null);
        priority.getItems().addAll(Priority.values());
        priority.setPromptText("Mọi ưu tiên");

        ComboBox<String> status = new ComboBox<>();
        status.getItems().add(null);
        status.getItems().addAll(app.tasks.list().stream().map(Task::columnName).distinct().toList());
        status.setPromptText("Mọi trạng thái");

        TableView<Task> table = new TableView<>();
        FilteredList<Task> filtered = new FilteredList<>(FXCollections.observableArrayList(app.tasks.list()));
        SortedList<Task> sorted = new SortedList<>(filtered);
        sorted.comparatorProperty().bind(table.comparatorProperty());
        table.setItems(sorted);

        addColumn(table, "Tiêu đề", Task::title, 260);
        addColumn(table, "Project", Task::projectName, 150);
        addPriorityColumn(table);
        addDeadlineColumn(table);
        addStatusColumn(table);
        addColumn(table, "Assignee", t -> t.assigneeName() == null ? "Chưa giao" : t.assigneeName(), 140);
        addColumn(table, "Checklist", t -> t.subtaskDone() + "/" + t.subtaskCount(), 95);

        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setPlaceholder(Ui.muted("Không có công việc phù hợp."));

        Runnable filter = () -> filtered.setPredicate(t ->
            (t.title() + " " + t.description()).toLowerCase(Locale.ROOT).contains(search.getText().toLowerCase(Locale.ROOT))
                && (project.getValue() == null || project.getValue().id() == t.projectId())
                && (priority.getValue() == null || priority.getValue() == t.priority())
                && (status.getValue() == null || status.getValue().equals(t.columnName()))
        );
        search.textProperty().addListener((o, oldVal, newVal) -> filter.run());
        project.setOnAction(e -> filter.run());
        priority.setOnAction(e -> filter.run());
        status.setOnAction(e -> filter.run());

        table.setRowFactory(v -> {
            TableRow<Task> row = new TableRow<>();
            row.itemProperty().addListener((o, oldVal, t) ->
                row.pseudoClassStateChanged(PseudoClass.getPseudoClass("overdue"), t != null && t.overdue())
            );
            row.setOnMouseClicked(e -> {
                if (e.getClickCount() == 2 && !row.isEmpty()) {
                    Task t = row.getItem();
                    TaskDialogController.open(t.id(), t.projectId(), null, null);
                }
            });
            row.setOnContextMenuRequested(e -> {
                if (row.isEmpty()) {
                    return;
                }
                Task t = row.getItem();
                ContextMenu menu = new ContextMenu();

                MenuItem open = new MenuItem("Mở chi tiết");
                open.setOnAction(x -> TaskDialogController.open(t.id(), t.projectId(), null, null));
                menu.getItems().add(open);

                Menu states = new Menu("Đổi trạng thái");
                for (var c : app.projects.columns(t.projectId())) {
                    MenuItem item = new MenuItem(c.name());
                    item.setOnAction(x -> Ui.safe(() -> {
                        app.tasks.move(t.id(), c.id(), Integer.MAX_VALUE);
                        MainLayoutController.current.refresh();
                    }));
                    states.getItems().add(item);
                }
                menu.getItems().add(states);

                Menu priorities = new Menu("Đổi ưu tiên");
                for (Priority p : Priority.values()) {
                    MenuItem item = new MenuItem(p.name());
                    item.setOnAction(x -> Ui.safe(() -> {
                        app.tasks.priority(t.id(), p);
                        MainLayoutController.current.refresh();
                    }));
                    priorities.getItems().add(item);
                }
                menu.getItems().add(priorities);

                MenuItem delete = new MenuItem("Xóa");
                delete.setOnAction(x -> Ui.safe(() -> {
                    if (Ui.confirm("Xóa task?")) {
                        app.tasks.delete(t.id());
                        MainLayoutController.current.refresh();
                    }
                }));
                menu.getItems().add(delete);
                menu.show(row, e.getScreenX(), e.getScreenY());
            });
            return row;
        });

        HBox headerRow = new HBox(
            12,
            Ui.title("Tất cả công việc"),
            Ui.spacer(),
            Ui.secondaryButton("Xuất CSV", Feather.DOWNLOAD, () -> {
                var file = Ui.files("CSV UTF-8", "*.csv").showSaveDialog(app.stage);
                if (file != null) {
                    try {
                        CsvUtil.write(file.toPath(), new ArrayList<>(sorted));
                        Ui.toast("Đã xuất danh sách đang lọc");
                    } catch (IOException e) {
                        throw new AppException("Không thể ghi CSV", e);
                    }
                }
            }),
            Ui.primaryButton("Task mới", Feather.PLUS, () -> MainLayoutController.current.newTask(null))
        );
        headerRow.setAlignment(Pos.CENTER_LEFT);

        HBox filterBar = new HBox(
            10,
            Ui.icon(Feather.FILTER, 15),
            search,
            project,
            priority,
            status,
            Ui.spacer(),
            Ui.ghostButton("Xóa lọc", Feather.X, () -> {
                search.clear();
                project.setValue(null);
                priority.setValue(null);
                status.setValue(null);
            })
        );
        filterBar.setAlignment(Pos.CENTER_LEFT);
        filterBar.getStyleClass().add("filter-bar");

        VBox top = new VBox(14, headerRow, filterBar);
        top.setPadding(new Insets(24, 28, 12, 28));
        root.setTop(top);
        root.setCenter(table);
        BorderPane.setMargin(table, new Insets(0, 28, 28, 28));
    }

    private <T> void addColumn(TableView<Task> table, String label, Function<Task, T> getter, double width) {
        TableColumn<Task, T> col = new TableColumn<>(label);
        col.setCellValueFactory(v -> new ReadOnlyObjectWrapper<>(getter.apply(v.getValue())));
        col.setPrefWidth(width);
        table.getColumns().add(col);
    }

    private void addPriorityColumn(TableView<Task> table) {
        TableColumn<Task, Priority> col = new TableColumn<>("Ưu tiên");
        col.setCellValueFactory(v -> new ReadOnlyObjectWrapper<>(v.getValue().priority()));
        col.setPrefWidth(110);
        col.setCellFactory(c -> new TableCell<>() {
            @Override
            protected void updateItem(Priority value, boolean empty) {
                super.updateItem(value, empty);
                setText(null);
                if (empty || value == null) {
                    setGraphic(null);
                    return;
                }
                Label badge = new Label(value.name());
                badge.getStyleClass().addAll("badge", value.name().toLowerCase(Locale.ROOT));
                setGraphic(badge);
            }
        });
        table.getColumns().add(col);
    }

    private void addStatusColumn(TableView<Task> table) {
        TableColumn<Task, String> col = new TableColumn<>("Trạng thái");
        col.setCellValueFactory(v -> new ReadOnlyObjectWrapper<>(v.getValue().columnName()));
        col.setPrefWidth(130);
        col.setCellFactory(c -> new TableCell<>() {
            @Override
            protected void updateItem(String value, boolean empty) {
                super.updateItem(value, empty);
                setText(null);
                if (empty || value == null) {
                    setGraphic(null);
                    return;
                }
                Label pill = new Label(value);
                pill.getStyleClass().add("status-pill");
                setGraphic(pill);
            }
        });
        table.getColumns().add(col);
    }

    private void addDeadlineColumn(TableView<Task> table) {
        TableColumn<Task, LocalDateTime> col = new TableColumn<>("Deadline");
        col.setCellValueFactory(v -> new ReadOnlyObjectWrapper<>(v.getValue().deadline()));
        col.setPrefWidth(150);
        col.setCellFactory(c -> new TableCell<>() {
            @Override
            protected void updateItem(LocalDateTime value, boolean empty) {
                super.updateItem(value, empty);
                setGraphic(null);
                if (empty || value == null) {
                    setText("—");
                    return;
                }
                Task task = getTableRow() == null ? null : getTableRow().getItem();
                Label pill = new Label(DateUtil.format(value));
                pill.getStyleClass().add("deadline-pill");
                if (task != null && task.overdue()) {
                    pill.getStyleClass().add("overdue");
                } else if (task != null && task.completedAt() == null && value.isBefore(LocalDateTime.now().plusHours(24))) {
                    pill.getStyleClass().add("due-soon");
                } else {
                    pill.getStyleClass().add("deadline-normal");
                }
                setText(null);
                setGraphic(pill);
            }
        });
        table.getColumns().add(col);
    }
}
