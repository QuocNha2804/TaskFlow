package com.taskflow.controller;

import com.taskflow.MainApp;
import com.taskflow.ui.Ui;
import com.taskflow.util.Validator;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.control.TextInputControl;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import org.kordamp.ikonli.feather.Feather;

public final class LoginController {

    @FXML
    private StackPane root;

    @FXML
    public void initialize() {
        if (!root.getStyleClass().contains("auth-root")) {
            root.getStyleClass().add("auth-root");
        }
        render(false);
    }

    private void render(boolean register) {
        MainApp app = MainApp.app;

        TextField username = new TextField();
        TextField email = new TextField();
        TextField name = new TextField();
        PasswordField password = new PasswordField();
        PasswordField repeat = new PasswordField();

        username.setPromptText("Tên đăng nhập");
        email.setPromptText("email@domain.com");
        name.setPromptText("Nguyễn Văn A");
        password.setPromptText("Ít nhất 8 ký tự");
        repeat.setPromptText("Nhập lại mật khẩu");

        CheckBox remember = new CheckBox("Ghi nhớ đăng nhập trong 30 ngày");

        Label validation = Ui.muted("");
        validation.setStyle("-fx-text-fill: #ef4444; -fx-font-weight: bold;");

        Button submit = Ui.primaryButton(
            register ? "Tạo tài khoản" : "Đăng nhập",
            register ? Feather.USER_PLUS : Feather.LOG_IN,
            () -> {
                if (register) {
                    app.auth.register(username.getText(), email.getText(), name.getText(), password.getText());
                    Ui.toast("Đăng ký thành công. Hãy đăng nhập.");
                    render(false);
                } else {
                    app.auth.login(username.getText(), password.getText(), remember.isSelected());
                    app.showMain();
                }
            }
        );
        submit.setMaxWidth(Double.MAX_VALUE);
        submit.setDefaultButton(true);
        submit.setDisable(true);

        Runnable validate = () -> {
            try {
                Validator.required(username.getText(), "Tên đăng nhập", 50);
                if (register) {
                    Validator.email(email.getText());
                    Validator.required(name.getText(), "Họ tên", 100);
                    Validator.password(password.getText());
                    if (!password.getText().equals(repeat.getText())) {
                        throw new IllegalArgumentException("Mật khẩu xác nhận chưa khớp.");
                    }
                } else {
                    Validator.required(password.getText(), "Mật khẩu", 100);
                }
                validation.setText("");
                submit.setDisable(false);
            } catch (Exception e) {
                validation.setText(e.getMessage());
                submit.setDisable(true);
            }
        };

        for (TextInputControl field : new TextInputControl[]{username, email, name, password, repeat}) {
            field.textProperty().addListener((o, oldVal, newVal) -> validate.run());
        }

        StackPane logo = new StackPane(Ui.icon(Feather.LAYERS, 18));
        logo.getStyleClass().add("brand-logo");
        Label brand = new Label("TaskFlow");
        brand.getStyleClass().add("page-title");
        HBox headerRow = new HBox(12, logo, brand);
        headerRow.setAlignment(Pos.CENTER_LEFT);

        Label subtitle = Ui.muted(
            register
                ? "Tạo tài khoản mới để bắt đầu quản lý công việc hiệu quả"
                : "Chào mừng trở lại · Tập trung vào điều quan trọng"
        );

        Button switchMode = Ui.ghostButton(
            register ? "Đã có tài khoản? Đăng nhập ngay" : "Chưa có tài khoản? Đăng ký",
            Feather.ARROW_RIGHT,
            () -> render(!register)
        );
        switchMode.setMaxWidth(Double.MAX_VALUE);

        VBox form = new VBox(14, headerRow, subtitle, Ui.field("Tên đăng nhập", username));
        if (register) {
            form.getChildren().addAll(
                Ui.field("Email", email),
                Ui.field("Họ tên", name)
            );
        }
        form.getChildren().add(Ui.field("Mật khẩu", password));
        if (register) {
            form.getChildren().add(Ui.field("Nhập lại mật khẩu", repeat));
        } else {
            form.getChildren().add(remember);
        }
        form.getChildren().addAll(validation, submit, switchMode);

        form.setMaxWidth(440);
        form.getStyleClass().add("auth-card");
        root.getChildren().setAll(form);
    }
}
