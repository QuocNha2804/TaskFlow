package com.taskflow.controller;

import com.taskflow.MainApp;
import com.taskflow.ui.Ui;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import org.kordamp.ikonli.feather.Feather;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;

public final class AnalyticsController {

    @FXML
    private BorderPane root;

    @FXML
    public void initialize() {
        MainApp app = MainApp.app;
        var tasks = app.tasks.list();
        var metrics = app.analytics.metrics(tasks);

        HBox summaryRow = new HBox(
            16,
            metricCard("Thời gian hoàn thành trung bình", String.format("%.1f giờ", metrics.averageHours()), Feather.CLOCK, "#06b6d4"),
            metricCard("Tỉ lệ hoàn thành đúng hạn", String.format("%.1f%%", metrics.onTimePercent()), Feather.CHECK_CIRCLE, "#10b981")
        );
        for (var node : summaryRow.getChildren()) {
            HBox.setHgrow(node, Priority.ALWAYS);
        }

        ComboBox<String> period = new ComboBox<>();
        period.getItems().addAll("8 tuần gần nhất", "6 tháng gần nhất");
        period.getSelectionModel().selectFirst();

        BarChart<String, Number> chart = new BarChart<>(new CategoryAxis(), new NumberAxis());
        chart.setTitle("Công việc hoàn thành theo thời gian");
        chart.setLegendVisible(false);

        Runnable refresh = () -> {
            XYChart.Series<String, Number> series = new XYChart.Series<>();
            boolean weeks = period.getSelectionModel().getSelectedIndex() == 0;
            int count = weeks ? 8 : 6;
            for (int i = count - 1; i >= 0; i--) {
                LocalDate start = weeks
                    ? LocalDate.now().with(DayOfWeek.MONDAY).minusWeeks(i)
                    : LocalDate.now().withDayOfMonth(1).minusMonths(i);
                LocalDate end = weeks ? start.plusWeeks(1) : start.plusMonths(1);
                long n = tasks.stream()
                    .filter(t -> t.completedAt() != null
                        && !t.completedAt().toLocalDate().isBefore(start)
                        && t.completedAt().toLocalDate().isBefore(end))
                    .count();
                series.getData().add(new XYChart.Data<>(start.toString(), n));
            }
            chart.getData().setAll(List.of(series));
        };
        period.setOnAction(e -> refresh.run());
        refresh.run();

        HBox chartHeader = new HBox(12, Ui.sectionTitle("Xu hướng hoàn thành"), Ui.spacer(), period);
        chartHeader.setAlignment(Pos.CENTER_LEFT);
        VBox chartCard = new VBox(12, chartHeader, chart);
        chartCard.getStyleClass().add("surface");

        FlowPane pies = new FlowPane(16, 16);
        for (var p : app.projects.list()) {
            var own = tasks.stream().filter(t -> t.projectId() == p.id()).toList();
            long done = own.stream().filter(t -> t.completedAt() != null).count();
            double rate = own.isEmpty() ? 0 : 100.0 * done / own.size();

            PieChart pie = new PieChart();
            pie.setPrefSize(380, 300);
            pie.setTitle(p.name() + " · " + String.format("%.1f%%", rate));
            pie.getData().addAll(
                new PieChart.Data("Hoàn thành", done),
                new PieChart.Data("Còn lại", own.size() - done)
            );
            VBox pieCard = new VBox(pie);
            pieCard.getStyleClass().add("surface");
            pies.getChildren().add(pieCard);
        }

        VBox page = new VBox(
            20,
            Ui.title("Thống kê & Báo cáo"),
            summaryRow,
            chartCard,
            Ui.sectionTitle("Tỉ lệ hoàn thành theo từng Project"),
            pies,
            Ui.muted("Đúng hạn chỉ tính task đã hoàn thành có deadline. Mỗi biểu đồ tròn hiển thị tỉ lệ hoàn thành của một project.")
        );
        page.setPadding(new Insets(26, 28, 28, 28));
        root.setCenter(Ui.scroll(page));
    }

    private VBox metricCard(String label, String value, Feather glyph, String colorHex) {
        StackPane iconBox = new StackPane(Ui.icon(glyph, 19, colorHex));
        iconBox.getStyleClass().add("kpi-icon-box");
        iconBox.setStyle("-fx-background-color: " + colorHex + "20;");

        Label val = new Label(value);
        val.getStyleClass().add("kpi-value");

        HBox top = new HBox(12, Ui.muted(label), Ui.spacer(), iconBox);
        top.setAlignment(Pos.CENTER_LEFT);

        VBox box = new VBox(10, top, val);
        box.getStyleClass().add("kpi");
        return box;
    }
}
