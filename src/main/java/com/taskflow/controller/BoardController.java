package com.taskflow.controller;

import com.taskflow.MainApp;
import com.taskflow.exception.ValidationException;
import com.taskflow.model.BoardColumn;
import com.taskflow.model.Project;
import com.taskflow.model.Task;
import com.taskflow.model.User;
import com.taskflow.model.enums.Priority;
import com.taskflow.ui.Ui;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Spinner;
import javafx.scene.control.TextField;
import javafx.scene.input.DragEvent;
import javafx.scene.input.TransferMode;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.stage.Stage;
import org.kordamp.ikonli.feather.Feather;

import java.util.Locale;
import java.util.Objects;

public final class BoardController {

    private static final String[] COL_COLORS = {"#3b82f6", "#f59e0b", "#8b5cf6", "#06b6d4"};

    @FXML
    private BorderPane root;

    private TextField search;
    private TextField tag;
    private ComboBox<Priority> priority;
    private ComboBox<User> assignee;
    private long pid;
    private HBox columns;

    @FXML
    public void initialize() {
        MainApp app = MainApp.app;
        Long selected = MainLayoutController.current.selectedProject;
        if (selected == null) {
            VBox empty = new VBox(12, Ui.icon(Feather.TRELLO, 32), Ui.muted("Chọn hoặc tạo project từ thanh bên để bắt đầu."));
            empty.getStyleClass().add("empty-state");
            root.setCenter(Ui.page("Kanban Board", empty));
            return;
        }
        pid = selected;
        Project project = app.projects.require(pid);

        String color = project.color() != null && project.color().matches("#[0-9a-fA-F]{6}")
            ? project.color()
            : "#6366f1";
        Label iconLabel = new Label(project.icon());
        iconLabel.setStyle("-fx-font-size: 22px; -fx-text-fill: white; -fx-font-weight: bold;");
        StackPane projectBadge = new StackPane(iconLabel);
        projectBadge.setMinSize(42, 42);
        projectBadge.setMaxSize(42, 42);
        projectBadge.setStyle("-fx-background-color: " + color + "; -fx-background-radius: 12;");

        Label title = Ui.title(project.name());
        Label subtitle = Ui.muted(project.description() == null || project.description().isBlank()
            ? "Quản lý tiến độ công việc theo cột Kanban"
            : project.description());
        VBox titleBox = new VBox(2, title, subtitle);

        HBox headerRow = new HBox(14, projectBadge, titleBox);
        headerRow.setAlignment(Pos.CENTER_LEFT);
        if (project.archived()) {
            Label archivedBadge = new Label("Lưu trữ");
            archivedBadge.getStyleClass().add("status-pill");
            headerRow.getChildren().add(archivedBadge);
        }
        headerRow.getChildren().addAll(
            Ui.spacer(),
            Ui.secondaryButton("Quản lý project", Feather.SLIDERS, () -> ProjectDialogController.open(project)),
            Ui.primaryButton("Thêm cột", Feather.PLUS, () -> columnDialog(null))
        );

        search = new TextField();
        search.setPromptText("Tìm tiêu đề / mô tả…");
        search.setPrefWidth(210);

        tag = new TextField();
        tag.setPromptText("Lọc tag…");
        tag.setPrefWidth(140);

        priority = new ComboBox<>();
        priority.getItems().add(null);
        priority.getItems().addAll(Priority.values());
        priority.setPromptText("Mọi ưu tiên");

        assignee = new ComboBox<>();
        assignee.getItems().add(null);
        assignee.getItems().addAll(app.projects.members(pid));
        assignee.setPromptText("Mọi thành viên");

        HBox filterBar = new HBox(
            10,
            Ui.icon(Feather.FILTER, 15),
            search,
            priority,
            assignee,
            tag,
            Ui.spacer(),
            Ui.ghostButton("Xóa lọc", Feather.X, () -> {
                search.clear();
                tag.clear();
                priority.setValue(null);
                assignee.setValue(null);
            })
        );
        filterBar.setAlignment(Pos.CENTER_LEFT);
        filterBar.getStyleClass().add("filter-bar");

        VBox topSection = new VBox(14, headerRow, filterBar);
        topSection.setPadding(new Insets(22, 28, 12, 28));
        root.setTop(topSection);

        columns = new HBox(18);
        columns.setPadding(new Insets(8, 28, 28, 28));
        ScrollPane scroll = new ScrollPane(columns);
        scroll.setFitToHeight(true);
        root.setCenter(scroll);

        search.textProperty().addListener((o, oldVal, newVal) -> render());
        tag.textProperty().addListener((o, oldVal, newVal) -> render());
        priority.valueProperty().addListener((o, oldVal, newVal) -> render());
        assignee.valueProperty().addListener((o, oldVal, newVal) -> render());

        render();
    }

    private void render() {
        columns.getChildren().clear();
        MainApp app = MainApp.app;
        var allTasks = app.tasks.project(pid);
        var cols = app.projects.columns(pid);

        for (int i = 0; i < cols.size(); i++) {
            BoardColumn colData = cols.get(i);
            var full = allTasks.stream().filter(t -> t.columnId() == colData.id()).toList();

            String dotColor = colData.done() ? "#10b981" : COL_COLORS[i % COL_COLORS.length];
            Circle dot = new Circle(5, Color.web(dotColor));

            Label colName = new Label(colData.name());
            colName.getStyleClass().add("column-title");

            Label countPill = new Label(
                colData.wipLimit() > 0 ? full.size() + " / " + colData.wipLimit() : Integer.toString(full.size())
            );
            countPill.getStyleClass().add("col-count-pill");
            if (colData.wipLimit() > 0 && full.size() > colData.wipLimit()) {
                countPill.getStyleClass().add("col-count-over");
            }

            Button colMenuBtn = Ui.iconButton(Feather.MORE_HORIZONTAL, "Cài đặt cột", () -> columnDialog(colData));
            HBox colHeader = new HBox(8, dot, colName, countPill, Ui.spacer(), colMenuBtn);
            colHeader.setAlignment(Pos.CENTER_LEFT);

            VBox list = new VBox(12);
            list.setMinHeight(120);
            VBox.setVgrow(list, javafx.scene.layout.Priority.ALWAYS);

            for (Task t : full) {
                if (matches(t)) {
                    VBox card = TaskCardController.card(t);
                    list.getChildren().add(card);
                    card.setOnDragOver(e -> {
                        if (valid(e)) {
                            e.acceptTransferModes(TransferMode.MOVE);
                            e.consume();
                        }
                    });
                    card.setOnDragDropped(e -> {
                        drop(e, colData.id(), full.indexOf(t) + (e.getY() > card.getHeight() / 2 ? 1 : 0));
                        e.consume();
                    });
                }
            }

            if (list.getChildren().isEmpty()) {
                VBox emptyCol = new VBox(8, Ui.icon(Feather.INBOX, 22), Ui.muted("Chưa có task phù hợp.\nKéo thả hoặc nhấn nút bên dưới."));
                emptyCol.getStyleClass().add("empty-state");
                list.getChildren().add(emptyCol);
            }

            Button addTaskBtn = new Button("Thêm công việc");
            addTaskBtn.setGraphic(Ui.icon(Feather.PLUS, 14));
            addTaskBtn.setGraphicTextGap(6);
            addTaskBtn.getStyleClass().add("btn-add-task");
            addTaskBtn.setMaxWidth(Double.MAX_VALUE);
            addTaskBtn.setOnAction(e -> Ui.safe(() -> TaskDialogController.open(null, pid, colData.id(), null)));

            VBox col = new VBox(14, colHeader, list, addTaskBtn);
            col.getStyleClass().add("kanban-column");
            col.setPrefWidth(315);
            col.setMinWidth(315);

            col.setOnDragEntered(e -> {
                if (valid(e) && !col.getStyleClass().contains("kanban-column-drag")) {
                    col.getStyleClass().add("kanban-column-drag");
                }
            });
            col.setOnDragExited(e -> col.getStyleClass().remove("kanban-column-drag"));
            col.setOnDragOver(e -> {
                if (valid(e)) {
                    e.acceptTransferModes(TransferMode.MOVE);
                    e.consume();
                }
            });
            col.setOnDragDropped(e -> {
                col.getStyleClass().remove("kanban-column-drag");
                drop(e, colData.id(), full.size());
            });

            columns.getChildren().add(col);
        }
    }

    private boolean matches(Task t) {
        String q = search.getText().toLowerCase(Locale.ROOT);
        return (t.title() + " " + t.description()).toLowerCase(Locale.ROOT).contains(q)
            && (priority.getValue() == null || priority.getValue() == t.priority())
            && (assignee.getValue() == null || Objects.equals(t.assigneeId(), assignee.getValue().id()))
            && t.tags().toLowerCase(Locale.ROOT).contains(tag.getText().toLowerCase(Locale.ROOT));
    }

    private boolean valid(DragEvent e) {
        return e.getDragboard().hasString() && e.getDragboard().getString().matches("taskflow:[0-9]+");
    }

    private void drop(DragEvent e, long column, int index) {
        if (!valid(e)) {
            return;
        }
        Ui.safe(() -> {
            long id = Long.parseLong(e.getDragboard().getString().substring(9));
            Task task = MainApp.app.tasks.get(id);
            if (task.projectId() != pid) {
                throw new ValidationException("Task không thuộc project này.");
            }
            int target = index;
            int original = MainApp.app.tasks.project(pid).stream()
                .filter(item -> item.columnId() == column)
                .map(Task::id)
                .toList()
                .indexOf(id);
            if (original >= 0 && original < index) {
                target--;
            }
            MainApp.app.tasks.move(id, column, target);
            e.setDropCompleted(true);
            render();
            MainLayoutController.current.refreshSidebar();
        });
        e.consume();
    }

    private void columnDialog(BoardColumn column) {
        MainApp app = MainApp.app;
        TextField name = new TextField(column == null ? "" : column.name());
        Spinner<Integer> wip = new Spinner<>(0, 1000, column == null ? 0 : Math.min(1000, column.wipLimit()));
        CheckBox done = new CheckBox("Đánh dấu là cột hoàn thành (Done)");
        done.setSelected(column != null && column.done());

        VBox form = Ui.page(
            column == null ? "Thêm cột mới" : "Cài đặt cột",
            Ui.field("Tên cột", name),
            Ui.field("WIP limit (0 = không giới hạn)", wip),
            done
        );
        form.setPrefWidth(420);
        Stage stage = Ui.modal("Cột Kanban", form);

        HBox actions = new HBox(10);
        actions.setAlignment(Pos.CENTER_LEFT);
        actions.getChildren().addAll(
            Ui.primaryButton("Lưu cột", Feather.CHECK, () -> {
                app.projects.column(column == null ? null : column.id(), pid, name.getText(), wip.getValue(), done.isSelected());
                stage.close();
                MainLayoutController.current.refresh();
            }),
            Ui.ghostButton("Đóng", null, stage::close)
        );
        if (column != null) {
            actions.getChildren().addAll(
                Ui.spacer(),
                Ui.dangerButton("Xóa cột", Feather.TRASH_2, () -> {
                    if (Ui.confirm("Xóa cột trống này?")) {
                        app.projects.deleteColumn(pid, column.id());
                        stage.close();
                        render();
                    }
                })
            );
        }
        form.getChildren().add(actions);
        stage.showAndWait();
    }
}
