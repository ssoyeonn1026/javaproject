package albaguard.ui.pages;

import albaguard.domain.Deduction;
import albaguard.domain.WorkRecord;
import albaguard.service.ValidationException;
import albaguard.service.RecordService;
import albaguard.ui.AppState;
import albaguard.ui.FormatUtils;
import albaguard.ui.Page;
import albaguard.ui.dialogs.DeductionDialog;
import albaguard.ui.dialogs.WorkRecordDialog;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.scene.control.ButtonType;

public class WorkRecordPage implements Page {

    private final RecordService recordService;
    private final AppState appState;
    private final VBox view = new VBox(18);
    private final GridPane calendar = new GridPane();
    private final Label dayTitle = new Label();
    private final TableView<WorkRecord> recordTable = new TableView<>();
    private final TableView<Deduction> deductionTable = new TableView<>();

    private YearMonth currentMonth;
    private LocalDate selectedDate;

    public WorkRecordPage(RecordService recordService, AppState appState) {
        this.recordService = recordService;
        this.appState = appState;
        this.currentMonth = appState.getCurrentMonth();
        this.selectedDate = currentMonth.atDay(1);
        buildView();
    }

    private void buildView() {
        view.setPadding(new Insets(24));

        Label title = new Label("근무 기록");
        title.setStyle("-fx-font-size: 22px; -fx-font-weight: bold;");

        calendar.setHgap(6);
        calendar.setVgap(6);
        calendar.setPadding(new Insets(12));
        calendar.setStyle("-fx-background-color: -color-bg-subtle; -fx-background-radius: 10;");

        dayTitle.setStyle("-fx-font-size: 16px; -fx-font-weight: bold;");
        Button addBtn = new Button("+ 추가");
        addBtn.setOnAction(e -> addRecord());
        Button editBtn = new Button("수정");
        editBtn.setOnAction(e -> editRecord());
        Button delBtn = new Button("삭제");
        delBtn.setOnAction(e -> deleteRecord());

        HBox recBar = new HBox(8, dayTitle, addBtn, editBtn, delBtn);
        recBar.setAlignment(Pos.CENTER_LEFT);

        setupRecordTable();
        recordTable.setPrefHeight(200);

        Label dedTitle = new Label("공제 기록");
        dedTitle.setStyle("-fx-font-size: 16px; -fx-font-weight: bold;");
        Button addDedBtn = new Button("+ 공제 추가");
        addDedBtn.setOnAction(e -> addDeduction());
        Button delDedBtn = new Button("공제 삭제");
        delDedBtn.setOnAction(e -> deleteDeduction());

        HBox dedBar = new HBox(8, dedTitle, addDedBtn, delDedBtn);
        dedBar.setAlignment(Pos.CENTER_LEFT);

        setupDeductionTable();
        deductionTable.setPrefHeight(160);

        view.getChildren().addAll(title, calendar, recBar, recordTable, dedBar, deductionTable);
    }

    private void setupRecordTable() {
        TableColumn<WorkRecord, String> c1 = new TableColumn<>("날짜");
        c1.setCellValueFactory(p -> new SimpleStringProperty(FormatUtils.formatDate(p.getValue().date())));
        TableColumn<WorkRecord, String> c2 = new TableColumn<>("출퇴근");
        c2.setCellValueFactory(p -> new SimpleStringProperty(
                FormatUtils.formatTime(p.getValue().clockIn()) + " ~ " + FormatUtils.formatTime(p.getValue().clockOut())));
        TableColumn<WorkRecord, String> c3 = new TableColumn<>("휴게");
        c3.setCellValueFactory(p -> new SimpleStringProperty(p.getValue().breakMinutes() + "분"));
        TableColumn<WorkRecord, String> c4 = new TableColumn<>("휴일");
        c4.setCellValueFactory(p -> new SimpleStringProperty(p.getValue().holiday() ? "휴일" : "-"));
        TableColumn<WorkRecord, String> c5 = new TableColumn<>("조기퇴근");
        c5.setCellValueFactory(p -> new SimpleStringProperty(p.getValue().earlyLeaveReason().label()));
        TableColumn<WorkRecord, String> c6 = new TableColumn<>("메모");
        c6.setCellValueFactory(p -> new SimpleStringProperty(p.getValue().memo() == null ? "" : p.getValue().memo()));

        recordTable.getColumns().setAll(c1, c2, c3, c4, c5, c6);
        recordTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        recordTable.setPlaceholder(new Label("이 날짜의 근무 기록이 없어요. + 추가로 기록하세요."));
    }

    private void setupDeductionTable() {
        TableColumn<Deduction, String> c1 = new TableColumn<>("날짜");
        c1.setCellValueFactory(p -> new SimpleStringProperty(FormatUtils.formatDate(p.getValue().date())));
        TableColumn<Deduction, String> c2 = new TableColumn<>("금액");
        c2.setCellValueFactory(p -> new SimpleStringProperty(FormatUtils.won(p.getValue().amount())));
        TableColumn<Deduction, String> c3 = new TableColumn<>("사유");
        c3.setCellValueFactory(p -> new SimpleStringProperty(p.getValue().reason()));

        deductionTable.getColumns().setAll(c1, c2, c3);
        deductionTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        deductionTable.setPlaceholder(new Label("이번 달 공제 기록이 없어요."));
    }

    private void rebuildCalendar(List<WorkRecord> monthRecords) {
        calendar.getChildren().clear();
        String[] weekHeaders = {"일", "월", "화", "수", "목", "금", "토"};
        for (int col = 0; col < 7; col++) {
            Label h = new Label(weekHeaders[col]);
            h.setMaxWidth(Double.MAX_VALUE);
            h.setAlignment(Pos.CENTER);
            h.setStyle("-fx-font-weight: bold; -fx-padding: 4;");
            calendar.add(h, col, 0);
        }

        int col = switch (currentMonth.atDay(1).getDayOfWeek()) {
            case SUNDAY -> 0;
            case MONDAY -> 1;
            case TUESDAY -> 2;
            case WEDNESDAY -> 3;
            case THURSDAY -> 4;
            case FRIDAY -> 5;
            case SATURDAY -> 6;
        };
        int row = 1;

        for (int day = 1; day <= currentMonth.lengthOfMonth(); day++) {
            LocalDate date = currentMonth.atDay(day);
            long count = monthRecords.stream().filter(r -> r.date().equals(date)).count();
            Button btn = new Button(count > 0 ? day + " (" + count + ")" : String.valueOf(day));
            btn.setMaxWidth(Double.MAX_VALUE);
            btn.setPrefHeight(40);
            GridPane.setHgrow(btn, Priority.ALWAYS);

            if (date.equals(selectedDate)) {
                btn.setStyle("-fx-font-weight: bold; -fx-background-color: -color-accent-emphasis; -fx-text-fill: white;");
            } else if (count > 0) {
                btn.setStyle("-fx-font-weight: bold; -fx-background-color: -color-accent-subtle;");
            }

            btn.setOnAction(e -> {
                selectedDate = date;
                refresh(currentMonth);
            });
            calendar.add(btn, col, row);
            col++;
            if (col == 7) {
                col = 0;
                row++;
            }
        }
    }

    private void addRecord() {
        new WorkRecordDialog(selectedDate, null).showAndGetRecord().ifPresent(r -> {
            try {
                recordService.addRecord(r);
                refresh(currentMonth);
            } catch (ValidationException ex) {
                showWarn(ex.getMessage());
            }
        });
    }

    private void editRecord() {
        WorkRecord target = recordTable.getSelectionModel().getSelectedItem();
        if (target == null) {
            showWarn("수정할 기록을 선택해 주세요.");
            return;
        }
        new WorkRecordDialog(target.date(), target).showAndGetRecord().ifPresent(updated -> {
            try {
                recordService.updateRecord(updated);
                refresh(currentMonth);
            } catch (ValidationException ex) {
                showWarn(ex.getMessage());
            }
        });
    }

    private boolean confirmDelete() {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION, "정말 삭제할까요?");
        alert.setHeaderText(null);
        return alert.showAndWait().filter(btn -> btn == ButtonType.OK).isPresent();
    }

    private void deleteRecord() {
        WorkRecord target = recordTable.getSelectionModel().getSelectedItem();
        if (target == null) {
            showWarn("삭제할 기록을 선택해 주세요.");
            return;
        }
        if (!confirmDelete()) {
            return;
        }
        recordService.deleteRecord(target.id());
        refresh(currentMonth);
    }

    private void addDeduction() {
        new DeductionDialog(selectedDate).showAndGetDeduction().ifPresent(d -> {
            try {
                recordService.addDeduction(d);
                refresh(currentMonth);
            } catch (ValidationException ex) {
                showWarn(ex.getMessage());
            }
        });
    }

    private void deleteDeduction() {
        Deduction target = deductionTable.getSelectionModel().getSelectedItem();
        if (target == null) {
            showWarn("삭제할 공제 기록을 선택해 주세요.");
            return;
        }
        if (!confirmDelete()) {
            return;
        }
        recordService.deleteDeduction(target.id());
        refresh(currentMonth);
    }

    private void showWarn(String msg) {
        new Alert(Alert.AlertType.WARNING, msg).showAndWait();
    }

    @Override
    public String title() {
        return "근무 기록";
    }

    @Override
    public Node getView() {
        return view;
    }

    @Override
    public void refresh(YearMonth month) {
        this.currentMonth = month;
        if (selectedDate == null || !YearMonth.from(selectedDate).equals(month)) {
            selectedDate = month.atDay(1);
        }
        dayTitle.setText(FormatUtils.formatDate(selectedDate) + " 기록");

        List<WorkRecord> monthRecords = recordService.getRecords(month);
        rebuildCalendar(monthRecords);
        recordTable.setItems(FXCollections.observableArrayList(
                monthRecords.stream().filter(r -> r.date().equals(selectedDate)).toList()
        ));
        deductionTable.setItems(FXCollections.observableArrayList(recordService.getDeductions(month)));
    }
}