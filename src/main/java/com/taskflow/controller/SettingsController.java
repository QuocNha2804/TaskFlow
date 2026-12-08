package com.taskflow.controller;

import com.taskflow.MainApp;
import com.taskflow.exception.AppException;
import com.taskflow.ui.ThemeManager;
import com.taskflow.ui.Ui;
import com.taskflow.ui.component.AvatarBadge;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ColorPicker;
import javafx.scene.control.ComboBox;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.stage.FileChooser;
import org.kordamp.ikonli.feather.Feather;

import java.io.IOException;

public final class SettingsController {

    @FXML
    private BorderPane root;

    @FXML
    public void initialize() {
        MainApp app = MainApp.app;

        CheckBox dark = new CheckBox("Giao diện tối (Dark Mode)");
        dark.setSelected(app.settings.dark());
        dark.setOnAction(e -> {
            app.settings.dark(dark.isSelected());
            ThemeManager.apply(root.getScene(), dark.isSelected());
        });

        CheckBox reminders = new CheckBox("Bật thông báo nhắc deadline");
        reminders.setSelected(app.settings.notifications());
        reminders.setOnAction(e -> app.settings.notifications(reminders.isSelected()));

        ComboBox<Integer> hours = new ComboBox<>();
        hours.getItems().addAll(1, 6, 24);
        hours.setValue(app.settings.reminderHours());
        hours.setOnAction(e -> app.settings.reminderHours(hours.getValue()));

        VBox appearanceCard = new VBox(
            12,
            Ui.row(Ui.icon(Feather.SLIDERS, 16, "#6366f1"), Ui.sectionTitle("Giao diện & Thông báo")),
            dark,
            reminders,
            Ui.field("Nhắc trước deadline (giờ)", hours),
            Ui.muted("Ứng dụng kiểm tra mỗi 5 phút khi đang mở; mỗi deadline chỉ nhắc một lần. Đổi deadline sẽ cho phép nhắc lại.")
        );
        appearanceCard.getStyleClass().add("surface");

        TextField name = new TextField(app.auth.user().fullName());
        TextField avatar = new TextField(app.auth.user().avatarUrl());
        ColorPicker color = new ColorPicker(Color.web(app.auth.user().avatarColor()));
        Button picture = Ui.secondaryButton("Chọn ảnh đại diện", Feather.IMAGE, () -> {
            FileChooser chooser = Ui.files("Ảnh PNG", "*.png");
            chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("JPEG", "*.jpg", "*.jpeg"));
            var file = chooser.showOpenDialog(app.stage);
            if (file != null) {
                avatar.setText(file.toURI().toString());
            }
        });

        HBox profilePreview = new HBox(
            14,
            new AvatarBadge(app.auth.user(), 48),
            new VBox(2, Ui.sectionTitle(app.auth.user().fullName()), Ui.muted("@" + app.auth.user().username()))
        );
        profilePreview.setAlignment(Pos.CENTER_LEFT);

        VBox profileCard = new VBox(
            12,
            Ui.row(Ui.icon(Feather.USER, 16, "#8b5cf6"), Ui.sectionTitle("Hồ sơ cá nhân")),
            profilePreview,
            Ui.row(Ui.field("Tên hiển thị", name), Ui.field("Màu avatar", color)),
            Ui.field("Ảnh đại diện (URI file hoặc URL)", Ui.row(avatar, picture)),
            Ui.primaryButton("Lưu hồ sơ", Feather.CHECK, () -> {
                String hex = String.format(
                    "#%02x%02x%02x",
                    (int) (color.getValue().getRed() * 255),
                    (int) (color.getValue().getGreen() * 255),
                    (int) (color.getValue().getBlue() * 255)
                );
                app.auth.profile(name.getText(), hex, avatar.getText());
                app.showMain();
                Ui.toast("Đã cập nhật hồ sơ");
            })
        );
        profileCard.getStyleClass().add("surface");

        PasswordField oldPassword = new PasswordField();
        PasswordField newPassword = new PasswordField();
        VBox passwordCard = new VBox(
            12,
            Ui.row(Ui.icon(Feather.LOCK, 16, "#f59e0b"), Ui.sectionTitle("Đổi mật khẩu")),
            Ui.row(Ui.field("Mật khẩu hiện tại", oldPassword), Ui.field("Mật khẩu mới", newPassword)),
            Ui.secondaryButton("Đổi mật khẩu", Feather.KEY, () -> {
                app.auth.password(oldPassword.getText(), newPassword.getText());
                oldPassword.clear();
                newPassword.clear();
                Ui.toast("Đã đổi mật khẩu và thu hồi các phiên ghi nhớ");
            })
        );
        passwordCard.getStyleClass().add("surface");

        VBox backupCard = new VBox(
            12,
            Ui.row(Ui.icon(Feather.DATABASE, 16, "#10b981"), Ui.sectionTitle("Sao lưu & Khôi phục")),
            Ui.muted("JSON chứa các project bạn tham gia, thành viên, task, tag, checklist, bình luận và lịch sử. Khôi phục tạo project bản sao do bạn sở hữu."),
            Ui.row(
                Ui.secondaryButton("Xuất JSON", Feather.DOWNLOAD, () -> {
                    var file = Ui.files("TaskFlow backup", "*.json").showSaveDialog(app.stage);
                    if (file != null) {
                        try {
                            app.exports.exportJson(file.toPath());
                            Ui.toast("Đã sao lưu JSON");
                        } catch (IOException e) {
                            throw new AppException("Không thể ghi file", e);
                        }
                    }
                }),
                Ui.secondaryButton("Nhập JSON", Feather.UPLOAD, () -> {
                    var file = Ui.files("TaskFlow backup", "*.json").showOpenDialog(app.stage);
                    if (file != null && Ui.confirm("Khôi phục thành project bản sao từ file này?")) {
                        try {
                            int count = app.exports.importJson(file.toPath());
                            MainLayoutController.current.refreshSidebar();
                            Ui.toast("Đã khôi phục " + count + " project");
                        } catch (IOException e) {
                            throw new AppException("Không thể đọc file", e);
                        }
                    }
                })
            )
        );
        backupCard.getStyleClass().add("surface");

        VBox page = new VBox(
            18,
            Ui.title("Cài đặt & Hồ sơ"),
            appearanceCard,
            profileCard,
            passwordCard,
            backupCard
        );
        page.setPadding(new Insets(26, 28, 28, 28));
        page.setMaxWidth(980);
        root.setCenter(Ui.scroll(page));
    }
}
