package com.taskflow.controller;

import com.taskflow.MainApp;
import com.taskflow.model.Project;
import com.taskflow.model.User;
import com.taskflow.ui.Ui;
import com.taskflow.ui.ViewManager;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ColorPicker;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.Separator;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.stage.Stage;
import org.kordamp.ikonli.feather.Feather;

public final class ProjectDialogController {

    private ProjectDialogController() {}

    public static void open(Project project) {
        MainApp app = MainApp.app;
        TextField name = new TextField(project == null ? "" : project.name());
        TextField icon = new TextField(project == null ? "◈" : project.icon());
        TextArea description = new TextArea(project == null ? "" : project.description());
        description.setPrefRowCount(3);
        ColorPicker color = new ColorPicker(Color.web(project == null ? "#6366f1" : project.color()));
        DatePicker start = new DatePicker(project == null ? null : project.startDate());
        DatePicker end = new DatePicker(project == null ? null : project.endDate());
        CheckBox archived = new CheckBox("Lưu trữ project");
        archived.setSelected(project != null && project.archived());

        VBox form = (VBox) ViewManager.load("component/project_dialog");
        form.getChildren().addAll(
            Ui.title(project == null ? "Tạo project mới" : "Quản lý project"),
            Ui.field("Tên project", name),
            Ui.field("Mô tả", description),
            Ui.row(Ui.field("Màu đại diện", color), Ui.field("Icon / ký hiệu", icon)),
            Ui.row(Ui.field("Ngày bắt đầu", start), Ui.field("Ngày kết thúc", end)),
            archived
        );
        form.setPrefWidth(620);
        Stage stage = Ui.modal("Project", Ui.scroll(form));

        if (project != null) {
            VBox members = new VBox(8);
            Runnable reload = () -> {
                members.getChildren().clear();
                for (User u : app.projects.members(project.id())) {
                    Label memberLabel = new Label(u + (u.id() == project.ownerId() ? " · Owner" : " · Member"));
                    HBox row = new HBox(
                        10,
                        memberLabel,
                        Ui.spacer(),
                        Ui.ghostButton("Xóa", Feather.USER_MINUS, () -> {
                            if (Ui.confirm("Xóa thành viên " + u.fullName() + "?")) {
                                app.projects.removeMember(project.id(), u.id());
                                stage.close();
                                open(app.projects.require(project.id()));
                            }
                        })
                    );
                    row.setAlignment(Pos.CENTER_LEFT);
                    members.getChildren().add(row);
                }
            };
            reload.run();

            TextField username = new TextField();
            username.setPromptText("Tên đăng nhập đã đăng ký");
            form.getChildren().addAll(
                new Separator(),
                Ui.sectionLabel("THÀNH VIÊN"),
                members,
                Ui.row(username, Ui.secondaryButton("Thêm thành viên", Feather.USER_PLUS, () -> {
                    app.projects.addMember(project.id(), username.getText());
                    reload.run();
                    username.clear();
                }))
            );
        }

        Button save = Ui.primaryButton("Lưu project", Feather.CHECK, () -> {
            String hex = String.format(
                "#%02x%02x%02x",
                (int) (color.getValue().getRed() * 255),
                (int) (color.getValue().getGreen() * 255),
                (int) (color.getValue().getBlue() * 255)
            );
            long id = app.projects.save(
                project == null ? null : project.id(),
                name.getText(),
                description.getText(),
                hex,
                icon.getText(),
                start.getValue(),
                end.getValue(),
                archived.isSelected()
            );
            MainLayoutController.current.selectedProject = id;
            stage.close();
            MainLayoutController.current.refresh();
            Ui.toast("Đã lưu project");
        });

        HBox actions = new HBox(10, save, Ui.ghostButton("Đóng", null, stage::close));
        actions.setAlignment(Pos.CENTER_LEFT);
        if (project != null) {
            actions.getChildren().addAll(
                Ui.spacer(),
                Ui.dangerButton("Xóa project", Feather.TRASH_2, () -> {
                    if (Ui.confirm("Xóa project cùng toàn bộ task?")) {
                        app.projects.delete(project.id());
                        stage.close();
                        MainLayoutController.current.selectedProject = null;
                        MainLayoutController.current.navigate("dashboard");
                        MainLayoutController.current.refreshSidebar();
                    }
                })
            );
        }
        form.getChildren().add(actions);
        stage.showAndWait();
    }
}
