package albaguard.ui;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.function.Consumer;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

public class CalendarGridComponent extends VBox {
    private static final String[] DAYS = {"일", "월", "화", "수", "목", "금", "토"};

    private YearMonth currentMonth;
    private LocalDate selectedDate;
    private final Label monthLabel = new Label();
    private final GridPane grid = new GridPane();
    private final Consumer<LocalDate> onDateSelected;

    public CalendarGridComponent(YearMonth initialMonth, Consumer<LocalDate> onDateSelected) {
        super(10);
        this.currentMonth = initialMonth != null ? initialMonth : YearMonth.now();
        this.selectedDate = LocalDate.now();
        this.onDateSelected = onDateSelected;

        Button prevBtn = new Button("<");
        Button nextBtn = new Button(">");
        prevBtn.setOnAction(e -> {
            this.currentMonth = this.currentMonth.minusMonths(1);
            render();
        });
        nextBtn.setOnAction(e -> {
            this.currentMonth = this.currentMonth.plusMonths(1);
            render();
        });

        HBox header = new HBox(12, prevBtn, monthLabel, nextBtn);
        header.setAlignment(Pos.CENTER_LEFT);

        grid.setHgap(6);
        grid.setVgap(6);
        for (int c = 0; c < 7; c++) {
            ColumnConstraints cc = new ColumnConstraints();
            cc.setPercentWidth(100.0 / 7.0);
            cc.setHgrow(Priority.ALWAYS);
            grid.getColumnConstraints().add(cc);
        }

        getChildren().addAll(header, grid);
        render();
    }

    public void render() {
        grid.getChildren().clear();
        monthLabel.setText(currentMonth.getYear() + "년 " + currentMonth.getMonthValue() + "월");
        monthLabel.setStyle("-fx-font-size: 15px; -fx-font-weight: bold;");

        for (int c = 0; c < 7; c++) {
            Label dayLbl = new Label(DAYS[c]);
            dayLbl.setMaxWidth(Double.MAX_VALUE);
            dayLbl.setAlignment(Pos.CENTER);
            dayLbl.setStyle("-fx-font-weight: bold; -fx-text-fill: #64748B; -fx-padding: 4px 0;");
            grid.add(dayLbl, c, 0);
        }

        LocalDate firstOfMonth = currentMonth.atDay(1);
        int startCol = firstOfMonth.getDayOfWeek().getValue() % 7; // 일=0 .. 토=6
        int daysInMonth = currentMonth.lengthOfMonth();

        int row = 1;
        int col = startCol;
        for (int day = 1; day <= daysInMonth; day++) {
            LocalDate date = currentMonth.atDay(day);
            Button cell = new Button(String.valueOf(day));
            cell.setMaxWidth(Double.MAX_VALUE);
            cell.setPrefHeight(44);

            boolean isSelected = date.equals(selectedDate);
            cell.setStyle(isSelected
                    ? "-fx-background-color: #2563EB; -fx-text-fill: white; -fx-background-radius: 8px; -fx-font-weight: bold;"
                    : "-fx-background-color: #FFFFFF; -fx-border-color: #E2E8F0; -fx-border-radius: 8px; -fx-background-radius: 8px;");

            cell.setOnAction(e -> {
                selectedDate = date;
                render();
                if (onDateSelected != null) {
                    onDateSelected.accept(date);
                }
            });

            grid.add(cell, col, row);
            col++;
            if (col == 7) {
                col = 0;
                row++;
            }
        }
    }
}