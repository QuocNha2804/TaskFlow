package com.taskflow.controller;

import com.taskflow.MainApp;
import com.taskflow.model.Project;
import com.taskflow.ui.ThemeManager;
import com.taskflow.ui.Ui;
import com.taskflow.ui.ViewManager;
import com.taskflow.ui.component.AvatarBadge;
import com.taskflow.ui.component.QuickSearchDialog;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Control;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Separator;
import javafx.scene.control.Tooltip;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import org.kordamp.ikonli.feather.Feather;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

public final class MainLayoutController {

    public static MainLayoutController current;
    public Long selectedProject;

    @FXML
    private BorderPane root;

    private VBox sidebar;
    private StackPane content;
    private Label breadcrumb;
    private Button themeBtn;
    private String screen = "dashboard";
    private final Map<String, Button> navButtons = new LinkedHashMap<>();
    private final Map<Long, VBox> projectCards = new LinkedHashMap<>();

    @FXML
    public void initialize() {
        current = this;
        MainApp app = MainApp.app;

        sidebar = new VBox(8);
        sidebar.setPrefWidth(256);
        sidebar.setPadding(new Insets(20, 16, 20, 16));
        sidebar.getStyleClass().add("sidebar");

        content = new StackPane();
        ScrollPane sideScroll = Ui.scroll(sidebar);
        sideScroll.setFitToHeight(true);
        sideScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        root.setLeft(sideScroll);
        root.setCenter(content);

        breadcrumb = Ui.muted("WORKSPACE  /  TỔNG QUAN");
        breadcrumb.setStyle("-fx-font-weight: bold; -fx-font-size: 12px;");

        Label searchLabel = new Label("Tìm kiếm nhanh…");
        searchLabel.getStyleClass().add("muted");
        Label kbd = new Label("Ctrl+K");
        kbd.getStyleClass().add("kbd-hint");
        HBox searchGraphic = new HBox(10, Ui.icon(Feather.SEARCH, 14), searchLabel, kbd);
        searchGraphic.setAlignment(Pos.CENTER_LEFT);
        Button searchBtn = new Button();
        searchBtn.setGraphic(searchGraphic);
        searchBtn.getStyleClass().add("search-trigger");
        searchBtn.setMaxHeight(Control.USE_PREF_SIZE);
        searchBtn.setOnAction(e -> Ui.safe(QuickSearchDialog::open));

        themeBtn = Ui.iconButton(
            app.settings.dark() ? Feather.SUN : Feather.MOON,
            "Chuyển giao diện Sáng / Tối",
            () -> {
                app.settings.dark(!app.settings.dark());
                ThemeManager.apply(root.getScene(), app.settings.dark());
                themeBtn.setGraphic(Ui.icon(app.settings.dark() ? Feather.SUN : Feather.MOON, 15));
            }
        );

        Label userName = new Label(app.auth.user().fullName());
        userName.setStyle("-fx-font-weight: bold;");
        Button logoutBtn = Ui.ghostButton("Đăng xuất", Feather.LOG_OUT, app::logout);

        HBox topbar = new HBox(12, breadcrumb, Ui.spacer(), searchBtn, themeBtn, new AvatarBadge(app.auth.user(), 32), userName, logoutBtn);
        topbar.setAlignment(Pos.CENTER_LEFT);
        topbar.setPadding(new Insets(12, 24, 12, 24));
        topbar.getStyleClass().add("topbar");
        root.setTop(topbar);

        root.addEventFilter(KeyEvent.KEY_PRESSED, e -> {
            if (e.isControlDown() && e.getCode() == KeyCode.K) {
                QuickSearchDialog.open();
                e.consume();
            }
            if (e.isControlDown() && e.getCode() == KeyCode.N) {
                newTask(null);
                e.consume();
            }
        });

        refreshSidebar();
        navigate("dashboard");
    }

    public void refreshSidebar() {
        MainApp app = MainApp.app;
        navButtons.clear();
        projectCards.clear();

        StackPane brandLogo = new StackPane(Ui.icon(Feather.LAYERS, 17));
        brandLogo.getStyleClass().add("brand-logo");
        Label brandTitle = new Label("TaskFlow");
        brandTitle.getStyleClass().add("brand-title");
        HBox brandRow = new HBox(10, brandLogo, brandTitle);
        brandRow.setAlignment(Pos.CENTER_LEFT);
        brandRow.setPadding(new Insets(0, 4, 6, 4));

        sidebar.getChildren().setAll(brandRow, Ui.sectionLabel("KHÔNG GIAN LÀM VIỆC"));

        record NavItem(String view, String label, Feather icon) {}
        NavItem[] items = {
            new NavItem("dashboard", "Tổng quan", Feather.LAYOUT),
            new NavItem("task_table", "Tất cả công việc", Feather.CHECK_SQUARE),
            new NavItem("calendar", "Lịch công việc", Feather.CALENDAR),
            new NavItem("analytics", "Thống kê", Feather.BAR_CHART_2),
            new NavItem("settings", "Cài đặt & Hồ sơ", Feather.SETTINGS)
        };

        for (NavItem item : items) {
            Button button = new Button(item.label());
            button.setGraphic(Ui.icon(item.icon(), 15));
            button.setGraphicTextGap(10);
            button.getStyleClass().add("nav-btn");
            button.setMaxWidth(Double.MAX_VALUE);
            button.setOnAction(e -> Ui.safe(() -> navigate(item.view())));
            navButtons.put(item.view(), button);
            sidebar.getChildren().add(button);
        }

        Button addProjectBtn = Ui.iconButton(Feather.PLUS, "Tạo project mới", () -> ProjectDialogController.open(null));
        HBox projectHeader = new HBox(8, Ui.sectionLabel("PROJECT"), Ui.spacer(), addProjectBtn);
        projectHeader.setAlignment(Pos.CENTER_LEFT);
        projectHeader.setPadding(new Insets(4, 2, 2, 4));

        sidebar.getChildren().addAll(new Separator(), projectHeader);

        var tasks = app.tasks.list();
        for (Project p : app.projects.list()) {
            var own = tasks.stream().filter(t -> t.projectId() == p.id()).toList();
            double rate = own.isEmpty() ? 0 : (double) own.stream().filter(t -> t.completedAt() != null).count() / own.size();
            int pct = (int) Math.round(rate * 100);

            String color = p.color() != null && p.color().matches("#[0-9a-fA-F]{6}") ? p.color() : "#6366f1";
            Circle dot = new Circle(5, Color.web(color));

            Label name = new Label((p.archived() ? "[Lưu trữ] " : "") + p.name());
            name.setStyle("-fx-font-weight: bold; -fx-font-size: 13px;");
            name.setMaxWidth(Double.MAX_VALUE);
            HBox.setHgrow(name, Priority.ALWAYS);

            Label pctLabel = Ui.muted(pct + "%");
            pctLabel.setStyle("-fx-font-size: 11px; -fx-font-weight: bold;");

            HBox topRow = new HBox(8, dot, name, pctLabel);
            topRow.setAlignment(Pos.CENTER_LEFT);

            ProgressBar bar = new ProgressBar(rate);
            bar.setMaxWidth(Double.MAX_VALUE);
            bar.getStyleClass().add("project-progress");
            bar.setStyle("-fx-accent: " + color + ";");

            VBox card = new VBox(6, topRow, bar);
            card.getStyleClass().add("project-card");
            card.setOnMouseClicked(e -> {
                selectedProject = p.id();
                navigate("board");
            });
            Tooltip.install(card, new Tooltip(p.name() + " · " + pct + "% hoàn thành"));

            projectCards.put(p.id(), card);
            sidebar.getChildren().add(card);
        }

        if (app.projects.list().isEmpty()) {
            sidebar.getChildren().add(Ui.muted("Tạo project đầu tiên bằng nút +"));
        }

        updateActiveState();
    }

    public void navigate(String view) {
        screen = view;
        updateActiveState();
        Parent page = ViewManager.load("view/" + view);
        content.getChildren().setAll(page);
        ViewManager.animate(page);
    }

    public void refresh() {
        refreshSidebar();
        navigate(screen);
    }

    public void newTask(LocalDate date) {
        Ui.safe(() -> {
            var available = MainApp.app.projects.list().stream().filter(p -> !p.archived()).toList();
            if (available.isEmpty()) {
                Ui.toast("Hãy tạo một project đang hoạt động trước.");
                return;
            }
            Project project = available.stream()
                .filter(x -> selectedProject != null && x.id() == selectedProject)
                .findFirst()
                .orElse(available.getFirst());
            TaskDialogController.open(null, project.id(), null, date);
        });
    }

    private void updateActiveState() {
        navButtons.forEach((view, btn) -> {
            btn.getStyleClass().remove("nav-btn-active");
            if (view.equals(screen)) {
                btn.getStyleClass().add("nav-btn-active");
            }
        });

        projectCards.forEach((pid, card) -> {
            card.getStyleClass().remove("project-card-active");
            if ("board".equals(screen) && selectedProject != null && selectedProject.equals(pid)) {
                card.getStyleClass().add("project-card-active");
            }
        });

        if (breadcrumb != null) {
            String section = switch (screen) {
                case "dashboard" -> "TỔNG QUAN";
                case "task_table" -> "TẤT CẢ CÔNG VIỆC";
                case "calendar" -> "LỊCH CÔNG VIỆC";
                case "analytics" -> "THỐNG KÊ";
                case "settings" -> "CÀI ĐẶT & HỒ SƠ";
                case "board" -> {
                    if (selectedProject != null) {
                        try {
                            yield MainApp.app.projects.require(selectedProject).name().toUpperCase();
                        } catch (Exception ignored) {
                            yield "KANBAN BOARD";
                        }
                    }
                    yield "KANBAN BOARD";
                }
                default -> "TASKFLOW";
            };
            breadcrumb.setText("WORKSPACE  /  " + section);
        }
    }
}
