package com.taskflow.controller;

import com.taskflow.MainApp;
import com.taskflow.dao.JdbcDao;
import com.taskflow.exception.AppException;
import com.taskflow.exception.ValidationException;
import com.taskflow.model.BoardColumn;
import com.taskflow.model.Task;
import com.taskflow.model.User;
import com.taskflow.model.enums.Priority;
import com.taskflow.ui.Ui;
import com.taskflow.util.DateUtil;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.Separator;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.input.KeyCombination;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import org.kordamp.ikonli.feather.Feather;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.TreeSet;

public final class TaskDialogController {

    @FXML
    private VBox root;

    private Long id;
    private long pid;
    private Stage stage;
    private TextField title;
    private TextField hour;
    private TextField tags;
    private TextArea description;
    private ComboBox<BoardColumn> column;
    private ComboBox<User> assignee;
    private ComboBox<Priority> priority;
    private DatePicker deadline;
    private VBox checklist;
    private VBox comments;
    private VBox activity;
    private ProgressBar progress;

    public static void open(Long id, long pid, Long column, LocalDate date) {
        Ui.safe(() -> {
            FXMLLoader loader = new FXMLLoader(TaskDialogController.class.getResource("/fxml/component/task_dialog.fxml"));
            VBox pane;
            try {
                pane = loader.load();
            } catch (IOException e) {
                throw new AppException("Không mở được chi tiết task", e);
            }
            TaskDialogController controller = loader.getController();
            controller.stage = Ui.modal("Chi tiết công việc", Ui.scroll(pane));
            controller.id = id;
            controller.pid = pid;
            controller.build(column, date);
            controller.stage.getScene().getAccelerators().put(
                new KeyCodeCombination(KeyCode.S, KeyCombination.CONTROL_DOWN),
                () -> Ui.safe(controller::save)
            );
            controller.stage.setWidth(820);
            controller.stage.setHeight(860);
            controller.stage.showAndWait();
        });
    }

    private void build(Long target, LocalDate date) {
        MainApp app = MainApp.app;
        Task task = id == null ? null : app.tasks.get(id);

        title = new TextField(task == null ? "" : task.title());
        description = new TextArea(task == null ? "" : task.description());
        description.setPrefRowCount(3);

        priority = new ComboBox<>();
        priority.getItems().setAll(Priority.values());
        priority.setValue(task == null ? Priority.MEDIUM : task.priority());

        column = new ComboBox<>();
        column.getItems().setAll(app.projects.columns(pid));
        column.setValue(
            column.getItems().stream()
                .filter(c -> task != null ? c.id() == task.columnId() : target != null && c.id() == target)
                .findFirst()
                .orElse(column.getItems().getFirst())
        );

        assignee = new ComboBox<>();
        assignee.getItems().add(null);
        assignee.getItems().addAll(app.projects.members(pid));
        assignee.setPromptText("Chưa giao");
        if (task != null && task.assigneeId() != null) {
            assignee.setValue(
                assignee.getItems().stream()
                    .filter(u -> u != null && u.id() == task.assigneeId())
                    .findFirst()
                    .orElse(null)
            );
        }

        deadline = new DatePicker(task == null ? date : (task.deadline() == null ? null : task.deadline().toLocalDate()));
        hour = new TextField(task == null || task.deadline() == null ? "23:59" : task.deadline().toLocalTime().toString());
        hour.setPrefWidth(95);

        tags = new TextField(task == null ? "" : task.tags());
        tags.setPromptText("backend, design, urgent");

        Set<String> names = new TreeSet<>();
        for (Task item : app.tasks.project(pid)) {
            for (String s : item.tags().split(",")) {
                if (!s.isBlank()) {
                    names.add(s.strip());
                }
            }
        }
        FlowPane pills = new FlowPane(8, 6);
        for (String name : names) {
            CheckBox check = new CheckBox(name);
            check.setSelected(Arrays.stream(tags.getText().split(",")).anyMatch(s -> s.strip().equals(name)));
            check.setOnAction(e -> {
                Set<String> selected = new LinkedHashSet<>();
                for (String s : tags.getText().split(",")) {
                    if (!s.isBlank()) {
                        selected.add(s.strip());
                    }
                }
                if (check.isSelected()) {
                    selected.add(name);
                } else {
                    selected.remove(name);
                }
                tags.setText(String.join(", ", selected));
            });
            pills.getChildren().add(check);
        }
        VBox tagChoices = new VBox(6, tags, pills);

        root.getChildren().setAll(
            Ui.title(task == null ? "Công việc mới" : task.title()),
            Ui.muted(app.projects.require(pid).name()),
            Ui.field("Tiêu đề *", title),
            Ui.field("Mô tả", description),
            Ui.row(Ui.field("Trạng thái", column), Ui.field("Ưu tiên", priority), Ui.field("Người được giao", assignee)),
            Ui.row(Ui.field("Deadline (xóa ngày để bỏ hạn)", deadline), Ui.field("Giờ HH:mm", hour)),
            Ui.field("Tags (chọn hoặc nhập, phân cách dấu phẩy)", tagChoices)
        );

        if (task != null) {
            root.getChildren().add(
                Ui.muted(
                    "Tạo: " + DateUtil.format(task.createdAt())
                        + " · Cập nhật: " + DateUtil.format(task.updatedAt())
                        + " · Hoàn thành: " + DateUtil.format(task.completedAt())
                )
            );
            checklist = new VBox(8);
            comments = new VBox(10);
            activity = new VBox(6);
            progress = new ProgressBar();
            progress.setMaxWidth(Double.MAX_VALUE);
            progress.getStyleClass().add("project-progress");

            TextField subInput = new TextField();
            subInput.setPromptText("Thêm mục checklist…");
            HBox.setHgrow(subInput, javafx.scene.layout.Priority.ALWAYS);

            TextArea commentInput = new TextArea();
            commentInput.setPromptText("Viết bình luận…");
            commentInput.setPrefRowCount(2);

            root.getChildren().addAll(
                new Separator(),
                Ui.sectionLabel("CHECKLIST"),
                progress,
                checklist,
                Ui.row(subInput, Ui.secondaryButton("Thêm", Feather.PLUS, () -> {
                    app.tasks.subtask(id, null, subInput.getText(), false);
                    subInput.clear();
                    reload();
                })),
                new Separator(),
                Ui.sectionLabel("BÌNH LUẬN"),
                comments,
                commentInput,
                Ui.secondaryButton("Gửi bình luận", Feather.SEND, () -> {
                    app.tasks.comment(id, commentInput.getText());
                    commentInput.clear();
                    reload();
                }),
                new Separator(),
                Ui.sectionLabel("LỊCH SỬ HOẠT ĐỘNG"),
                activity
            );
            reload();
        } else {
            root.getChildren().add(Ui.muted("Lưu task trước để thêm checklist, bình luận và xem lịch sử."));
        }

        Button saveBtn = Ui.primaryButton("Lưu · Ctrl+S", Feather.CHECK, this::save);
        HBox actions = new HBox(10, saveBtn, Ui.ghostButton("Đóng", null, stage::close));
        actions.setAlignment(Pos.CENTER_LEFT);
        if (id != null) {
            actions.getChildren().addAll(
                Ui.spacer(),
                Ui.dangerButton("Xóa task", Feather.TRASH_2, () -> {
                    if (Ui.confirm("Xóa task và toàn bộ checklist, bình luận?")) {
                        app.tasks.delete(id);
                        stage.close();
                        MainLayoutController.current.refresh();
                        Ui.toast("Đã xóa task");
                    }
                })
            );
        }
        root.getChildren().add(actions);
        stage.setOnHidden(e -> MainLayoutController.current.refresh());
    }

    private void save() {
        LocalDateTime value;
        try {
            value = DateUtil.deadline(deadline.getValue(), hour.getText());
        } catch (DateTimeParseException e) {
            throw new ValidationException("Giờ cần đúng HH:mm, ví dụ 17:30.");
        }
        MainApp.app.tasks.save(
            id,
            pid,
            column.getValue().id(),
            title.getText(),
            description.getText(),
            priority.getValue(),
            value,
            assignee.getValue() == null ? null : assignee.getValue().id(),
            tags.getText()
        );
        stage.close();
        Ui.toast("Đã lưu công việc");
    }

    private void reload() {
        MainApp app = MainApp.app;
        checklist.getChildren().clear();
        var subs = app.tasks.subtasks(id);
        long done = subs.stream().filter(s -> JdbcDao.bool(s, "is_completed")).count();
        progress.setProgress(subs.isEmpty() ? 0 : (double) done / subs.size());

        for (var sub : subs) {
            long key = JdbcDao.number(sub, "id");
            CheckBox check = new CheckBox(JdbcDao.string(sub, "title"));
            check.setSelected(JdbcDao.bool(sub, "is_completed"));
            check.setOnAction(e -> Ui.safe(() -> {
                app.tasks.subtask(id, key, check.getText(), check.isSelected());
                reload();
            }));
            HBox row = new HBox(
                8,
                check,
                Ui.spacer(),
                Ui.iconButton(Feather.EDIT_2, "Sửa", () -> {
                    String text = Ui.input("Sửa checklist", check.getText());
                    if (text != null) {
                        app.tasks.subtask(id, key, text, check.isSelected());
                        reload();
                    }
                }),
                Ui.iconButton(Feather.TRASH_2, "Xóa", () -> {
                    if (Ui.confirm("Xóa mục checklist?")) {
                        app.tasks.deleteSubtask(id, key);
                        reload();
                    }
                })
            );
            row.setAlignment(Pos.CENTER_LEFT);
            checklist.getChildren().add(row);
        }

        comments.getChildren().clear();
        for (var c : app.tasks.comments(id)) {
            Label meta = Ui.muted(JdbcDao.string(c, "full_name") + " · " + DateUtil.format(JdbcDao.time(c, "created_at")));
            Label body = new Label(JdbcDao.string(c, "content"));
            body.setWrapText(true);
            VBox box = new VBox(6, meta, body);
            box.getStyleClass().add("comment-card");
            if (JdbcDao.number(c, "user_id") == app.auth.user().id()
                || app.projects.require(pid).ownerId() == app.auth.user().id()) {
                box.getChildren().add(
                    Ui.ghostButton("Xóa bình luận", Feather.TRASH_2, () -> {
                        if (Ui.confirm("Xóa bình luận?")) {
                            app.tasks.deleteComment(id, JdbcDao.number(c, "id"));
                            reload();
                        }
                    })
                );
            }
            comments.getChildren().add(box);
        }

        activity.getChildren().clear();
        for (var log : app.tasks.activity(id)) {
            activity.getChildren().add(
                Ui.muted(
                    DateUtil.format(JdbcDao.time(log, "created_at"))
                        + " · " + JdbcDao.string(log, "full_name")
                        + " · " + JdbcDao.string(log, "action")
                )
            );
        }
    }
}
