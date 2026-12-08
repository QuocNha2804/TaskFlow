package com.taskflow.controller;

import com.taskflow.model.Task;
import com.taskflow.model.User;
import com.taskflow.ui.Ui;
import com.taskflow.ui.ViewManager;
import com.taskflow.ui.component.AvatarBadge;
import com.taskflow.util.DateUtil;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.Tooltip;
import javafx.scene.input.ClipboardContent;
import javafx.scene.input.Dragboard;
import javafx.scene.input.TransferMode;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import org.kordamp.ikonli.feather.Feather;

import java.time.LocalDateTime;
import java.util.Locale;

public final class TaskCardController {

    private TaskCardController() {}

    public static VBox card(Task task) {
        VBox box = (VBox) ViewManager.load("component/task_card");

        String stripe = switch (task.priority()) {
            case LOW -> "#10b981";
            case MEDIUM -> "#3b82f6";
            case HIGH -> "#f59e0b";
            case URGENT -> "#ef4444";
        };
        box.setStyle(
            "-fx-border-width: 4 1 1 1;"
            + " -fx-border-color: " + stripe + " -tf-border -tf-border -tf-border;"
        );

        Label priorityBadge = new Label(task.priority().name());
        priorityBadge.getStyleClass().addAll("badge", task.priority().name().toLowerCase(Locale.ROOT));

        HBox topRow = new HBox(8, priorityBadge, Ui.spacer());
        topRow.setAlignment(Pos.CENTER_LEFT);

        if (task.deadline() != null) {
            boolean dueSoon = task.completedAt() == null
                && !task.overdue()
                && task.deadline().isBefore(LocalDateTime.now().plusHours(24));
            String deadlineClass = task.overdue() ? "overdue" : (dueSoon ? "due-soon" : "deadline-normal");
            Label deadlinePill = new Label(DateUtil.format(task.deadline()), Ui.icon(Feather.CLOCK, 11));
            deadlinePill.setGraphicTextGap(5);
            deadlinePill.getStyleClass().addAll("deadline-pill", deadlineClass);
            topRow.getChildren().add(deadlinePill);
        }

        Label title = new Label(task.title());
        title.setWrapText(true);
        title.getStyleClass().add("card-title");

        box.getChildren().addAll(topRow, title);

        if (task.tags() != null && !task.tags().isBlank()) {
            FlowPane pills = new FlowPane(6, 6);
            for (String rawName : task.tags().split(",")) {
                String tagName = rawName.strip();
                if (!tagName.isEmpty()) {
                    Label tag = new Label(tagName);
                    tag.getStyleClass().add("tag");
                    tag.setStyle(Ui.tagStyle(tagName));
                    pills.getChildren().add(tag);
                }
            }
            if (!pills.getChildren().isEmpty()) {
                box.getChildren().add(pills);
            }
        }

        if (task.subtaskCount() > 0) {
            ProgressBar subProgress = new ProgressBar((double) task.subtaskDone() / task.subtaskCount());
            subProgress.setMaxWidth(Double.MAX_VALUE);
            subProgress.getStyleClass().add("project-progress");
            subProgress.setStyle("-fx-accent: " + (task.subtaskDone() == task.subtaskCount() ? "#10b981" : "#6366f1") + ";");
            box.getChildren().add(subProgress);
        }

        Label subLabel = new Label(task.subtaskDone() + "/" + task.subtaskCount(), Ui.icon(Feather.CHECK_SQUARE, 12));
        subLabel.setGraphicTextGap(5);
        subLabel.getStyleClass().add("card-meta");

        Label commentLabel = new Label(Integer.toString(task.commentCount()), Ui.icon(Feather.MESSAGE_CIRCLE, 12));
        commentLabel.setGraphicTextGap(5);
        commentLabel.getStyleClass().add("card-meta");

        HBox footer = new HBox(12, subLabel, commentLabel, Ui.spacer());
        footer.setAlignment(Pos.CENTER_LEFT);

        if (task.assigneeId() != null) {
            AvatarBadge avatar = new AvatarBadge(
                new User(task.assigneeId(), "", "", task.assigneeName(), task.assigneeColor(), task.assigneeAvatarUrl()),
                26
            );
            Tooltip.install(avatar, new Tooltip(task.assigneeName()));
            footer.getChildren().add(avatar);
        } else {
            Label unassigned = Ui.muted("Chưa giao");
            unassigned.setStyle("-fx-font-size: 11px;");
            footer.getChildren().add(unassigned);
        }

        box.getChildren().add(footer);

        box.setOnMouseClicked(e -> {
            if (e.getClickCount() == 2) {
                TaskDialogController.open(task.id(), task.projectId(), null, null);
            }
        });
        box.setOnDragDetected(e -> {
            Dragboard dragboard = box.startDragAndDrop(TransferMode.MOVE);
            ClipboardContent content = new ClipboardContent();
            content.putString("taskflow:" + task.id());
            dragboard.setContent(content);
            e.consume();
        });

        return box;
    }
}
