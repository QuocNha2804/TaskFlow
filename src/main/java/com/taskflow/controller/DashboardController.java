package com.taskflow.controller;

import com.taskflow.MainApp;
import com.taskflow.dao.JdbcDao;
import com.taskflow.model.Task;
import com.taskflow.ui.Ui;
import com.taskflow.util.DateUtil;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import org.kordamp.ikonli.feather.Feather;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.Map;

public final class DashboardController {

    @FXML
    private BorderPane root;

    @FXML
    public void initialize() {
        MainApp app = MainApp.app;
        var tasks = app.tasks.list();
        var metrics = app.analytics.metrics(tasks);
        long activeProjects = app.projects.list().stream().filter(p -> !p.archived()).count();

        VBox greetingBox = new VBox(
            4,
            Ui.title("Tổng quan"),
            Ui.muted("Xin chào, " + app.auth.user().fullName() + " · Hôm nay bạn muốn hoàn thành điều gì?")
        );
        HBox header = new HBox(
            16,
            greetingBox,
            Ui.spacer(),
            Ui.primaryButton("Công việc mới", Feather.PLUS, () -> MainLayoutController.current.newTask(null))
        );
        header.setAlignment(Pos.CENTER_LEFT);

        HBox kpis = new HBox(
            16,
            kpi("Task hôm nay", metrics.today(), Feather.SUN, "#6366f1"),
            kpi("Task quá hạn", metrics.overdue(), Feather.ALERT_TRIANGLE, "#ef4444"),
            kpi("Hoàn thành tuần này", metrics.completedWeek(), Feather.CHECK_CIRCLE, "#10b981"),
            kpi("Project đang chạy", activeProjects, Feather.FOLDER, "#8b5cf6")
        );
        for (var node : kpis.getChildren()) {
            HBox.setHgrow(node, Priority.ALWAYS);
        }

        PieChart pie = new PieChart();
        pie.setTitle("Trạng thái công việc");
        Map<String, Long> counts = new LinkedHashMap<>();
        for (Task t : tasks) {
            counts.merge(t.columnName(), 1L, Long::sum);
        }
        counts.forEach((name, n) -> pie.getData().add(new PieChart.Data(name, n)));
        VBox pieCard = new VBox(pie);
        pieCard.getStyleClass().add("surface");
        pieCard.setPrefWidth(420);

        BarChart<String, Number> bar = new BarChart<>(new CategoryAxis(), new NumberAxis());
        bar.setTitle("Hoàn thành trong 7 ngày");
        bar.setLegendVisible(false);
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        app.analytics.completions(tasks, 7)
            .forEach((d, n) -> series.getData().add(new XYChart.Data<>(d.getDayOfMonth() + "/" + d.getMonthValue(), n)));
        bar.getData().add(series);
        VBox barCard = new VBox(bar);
        barCard.getStyleClass().add("surface");
        HBox.setHgrow(barCard, Priority.ALWAYS);

        HBox charts = new HBox(16, pieCard, barCard);

        ListView<Task> dueList = new ListView<>();
        dueList.setPrefHeight(260);
        dueList.setPlaceholder(Ui.muted("Không có task sắp đến hạn. Bạn đang làm rất tốt!"));
        dueList.getItems().setAll(
            tasks.stream()
                .filter(t -> t.completedAt() == null && t.deadline() != null)
                .sorted(Comparator.comparing(Task::deadline))
                .limit(12)
                .toList()
        );
        dueList.setCellFactory(v -> new ListCell<>() {
            @Override
            protected void updateItem(Task t, boolean empty) {
                super.updateItem(t, empty);
                if (empty || t == null) {
                    setText(null);
                    setGraphic(null);
                    return;
                }
                Label title = new Label(t.title());
                title.setStyle("-fx-font-weight: bold;");
                Label project = new Label(t.projectName());
                project.getStyleClass().add("status-pill");
                Label deadline = new Label(DateUtil.format(t.deadline()), Ui.icon(Feather.CLOCK, 11));
                deadline.setGraphicTextGap(5);
                deadline.getStyleClass().addAll("deadline-pill", t.overdue() ? "overdue" : "due-soon");
                HBox row = new HBox(10, title, Ui.spacer(), project, deadline);
                row.setAlignment(Pos.CENTER_LEFT);
                setGraphic(row);
                setText(null);
            }
        });
        dueList.setOnMouseClicked(e -> {
            Task t = dueList.getSelectionModel().getSelectedItem();
            if (t != null) {
                TaskDialogController.open(t.id(), t.projectId(), null, null);
            }
        });
        VBox dueCard = new VBox(12, Ui.sectionTitle("Sắp đến hạn & Quá hạn"), dueList);
        dueCard.getStyleClass().add("surface");

        VBox recentRows = new VBox(8);
        for (var log : app.tasks.recent()) {
            Label time = Ui.muted(DateUtil.format(JdbcDao.time(log, "created_at")));
            Label taskTitle = new Label(JdbcDao.string(log, "title"));
            taskTitle.setStyle("-fx-font-weight: bold;");
            Label action = Ui.muted(JdbcDao.string(log, "action"));
            HBox logRow = new HBox(10, Ui.icon(Feather.ACTIVITY, 14, "#6366f1"), taskTitle, action, Ui.spacer(), time);
            logRow.setAlignment(Pos.CENTER_LEFT);
            recentRows.getChildren().add(logRow);
        }
        if (recentRows.getChildren().isEmpty()) {
            recentRows.getChildren().add(Ui.muted("Hoạt động của bạn sẽ xuất hiện ở đây."));
        }
        VBox recentCard = new VBox(12, Ui.sectionTitle("Hoạt động gần đây"), recentRows);
        recentCard.getStyleClass().add("surface");

        VBox page = new VBox(20, header, kpis, charts, dueCard, recentCard);
        page.setPadding(new javafx.geometry.Insets(26, 28, 28, 28));
        root.setCenter(Ui.scroll(page));
    }

    private VBox kpi(String label, long value, Feather glyph, String colorHex) {
        StackPane iconBox = new StackPane(Ui.icon(glyph, 19, colorHex));
        iconBox.getStyleClass().add("kpi-icon-box");
        iconBox.setStyle("-fx-background-color: " + colorHex + "20;");

        Label val = new Label(Long.toString(value));
        val.getStyleClass().add("kpi-value");

        HBox top = new HBox(12, Ui.muted(label), Ui.spacer(), iconBox);
        top.setAlignment(Pos.CENTER_LEFT);

        VBox box = new VBox(10, top, val);
        box.getStyleClass().add("kpi");
        box.setMaxWidth(Double.MAX_VALUE);
        return box;
    }
}
