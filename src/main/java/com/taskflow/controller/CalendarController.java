package com.taskflow.controller;

import com.taskflow.MainApp;
import com.taskflow.model.Task;
import com.taskflow.ui.Ui;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import org.kordamp.ikonli.feather.Feather;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public final class CalendarController {

    private static final DateTimeFormatter DAY_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    @FXML
    private BorderPane root;

    private YearMonth month = YearMonth.now();
    private LocalDate selected = LocalDate.now();
    private final VBox dayPanel = new VBox(12);
    private final GridPane grid = new GridPane();
    private final Label heading = Ui.sectionTitle("");

    @FXML
    public void initialize() {
        HBox navBar = new HBox(
            10,
            Ui.iconButton(Feather.CHEVRON_LEFT, "Tháng trước", () -> {
                month = month.minusMonths(1);
                render();
            }),
            heading,
            Ui.iconButton(Feather.CHEVRON_RIGHT, "Tháng sau", () -> {
                month = month.plusMonths(1);
                render();
            }),
            Ui.spacer(),
            Ui.secondaryButton("Hôm nay", Feather.CALENDAR, () -> {
                selected = LocalDate.now();
                month = YearMonth.now();
                render();
            })
        );
        navBar.setAlignment(Pos.CENTER_LEFT);
        navBar.getStyleClass().add("filter-bar");

        VBox top = new VBox(14, Ui.title("Lịch công việc"), navBar);
        top.setPadding(new Insets(24, 28, 12, 28));
        root.setTop(top);

        grid.setHgap(8);
        grid.setVgap(8);
        grid.setPadding(new Insets(4, 18, 24, 28));
        for (int i = 0; i < 7; i++) {
            ColumnConstraints col = new ColumnConstraints();
            col.setPercentWidth(100.0 / 7);
            grid.getColumnConstraints().add(col);
        }

        dayPanel.setPrefWidth(330);
        dayPanel.getStyleClass().add("surface");
        VBox rightWrapper = new VBox(dayPanel);
        rightWrapper.setPadding(new Insets(4, 28, 24, 0));

        root.setCenter(grid);
        root.setRight(Ui.scroll(rightWrapper));

        render();
    }

    private void render() {
        heading.setText("Tháng " + month.getMonthValue() + " / " + month.getYear());
        grid.getChildren().clear();

        var tasks = MainApp.app.tasks.list();
        String[] names = {"Thứ 2", "Thứ 3", "Thứ 4", "Thứ 5", "Thứ 6", "Thứ 7", "CN"};
        for (int i = 0; i < 7; i++) {
            Label dayName = Ui.sectionLabel(names[i].toUpperCase(Locale.ROOT));
            dayName.setPadding(new Insets(0, 0, 4, 6));
            grid.add(dayName, i, 0);
        }

        LocalDate today = LocalDate.now();
        LocalDate start = month.atDay(1).minusDays(month.atDay(1).getDayOfWeek().getValue() - 1);

        for (int i = 0; i < 42; i++) {
            LocalDate date = start.plusDays(i);
            var own = tasks.stream()
                .filter(t -> t.deadline() != null && t.deadline().toLocalDate().equals(date))
                .toList();

            Label dayNum = new Label(Integer.toString(date.getDayOfMonth()));
            dayNum.setStyle("-fx-font-weight: bold;");
            if (date.equals(today)) {
                dayNum.getStyleClass().add("today-badge");
            }

            HBox cellTop = new HBox(6, dayNum, Ui.spacer());
            cellTop.setAlignment(Pos.CENTER_LEFT);
            if (!own.isEmpty()) {
                Label count = new Label(Integer.toString(own.size()));
                count.getStyleClass().add("col-count-pill");
                cellTop.getChildren().add(count);
            }

            VBox cell = new VBox(5, cellTop);
            cell.getStyleClass().add("calendar-day");
            cell.setMinHeight(86);
            cell.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);

            if (!YearMonth.from(date).equals(month)) {
                cell.setOpacity(0.45);
            }
            if (date.equals(selected)) {
                cell.getStyleClass().add("selected-day");
            }

            for (Task t : own.stream().limit(2).toList()) {
                Label chip = new Label(t.title());
                chip.setMaxWidth(Double.MAX_VALUE);
                chip.getStyleClass().addAll(
                    "calendar-chip",
                    t.overdue() ? "overdue" : t.priority().name().toLowerCase(Locale.ROOT)
                );
                cell.getChildren().add(chip);
            }
            if (own.size() > 2) {
                Label more = Ui.muted("+" + (own.size() - 2) + " nữa");
                more.setStyle("-fx-font-size: 11px;");
                cell.getChildren().add(more);
            }

            cell.setOnMouseClicked(e -> {
                selected = date;
                render();
            });
            grid.add(cell, i % 7, i / 7 + 1);
            GridPane.setVgrow(cell, Priority.ALWAYS);
        }

        dayPanel.getChildren().setAll(
            Ui.sectionTitle("Ngày " + selected.format(DAY_FORMAT)),
            Ui.primaryButton("Thêm task ngày này", Feather.PLUS, () -> MainLayoutController.current.newTask(selected))
        );
        for (Task t : tasks) {
            if (t.deadline() != null && t.deadline().toLocalDate().equals(selected)) {
                dayPanel.getChildren().add(TaskCardController.card(t));
            }
        }
        if (dayPanel.getChildren().size() == 2) {
            VBox empty = new VBox(8, Ui.icon(Feather.CALENDAR, 22), Ui.muted("Ngày này chưa có công việc."));
            empty.getStyleClass().add("empty-state");
            dayPanel.getChildren().add(empty);
        }
    }
}
