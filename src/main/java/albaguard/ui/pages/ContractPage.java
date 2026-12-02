package albaguard.ui.pages;

import albaguard.domain.BusinessSize;
import albaguard.domain.Contract;
import albaguard.service.ValidationException;
import albaguard.service.RecordService;
import albaguard.ui.FormatUtils;
import albaguard.ui.Page;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.YearMonth;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

public class ContractPage implements Page {

    private final RecordService recordService;
    private final Runnable onSaved;
    private final VBox view = new VBox(16);

    private final TextField workplaceField = new TextField();
    private final TextField wageField = new TextField();
    private final DatePicker startPicker = new DatePicker(LocalDate.now());
    private final DatePicker endPicker = new DatePicker();
    private final Map<DayOfWeek, CheckBox> dayChecks = new LinkedHashMap<>();
    private final TextField startTimeField = new TextField("18:00");
    private final TextField endTimeField = new TextField("23:00");
    private final TextField breakField = new TextField("30");
    private final CheckBox probationCheck = new CheckBox("수습 적용");
    private final DatePicker probationEndPicker = new DatePicker();
    private final ComboBox<BusinessSize> sizeCombo = new ComboBox<>();
    private final CheckBox writtenCheck = new CheckBox("근로계약서 작성");

    public ContractPage(RecordService recordService, Runnable onSaved) {
        this.recordService = recordService;
        this.onSaved = onSaved;
        buildView();
    }

    private void buildView() {
        view.setPadding(new Insets(24));

        Label title = new Label("근로 조건 설정");
        title.setStyle("-fx-font-size: 22px; -fx-font-weight: bold;");

        GridPane form = new GridPane();
        form.setHgap(12);
        form.setVgap(12);
        form.setPadding(new Insets(20));
        form.setStyle("-fx-background-color: -color-bg-subtle; -fx-background-radius: 10;");

        workplaceField.setPromptText("예: 행복 편의점");
        wageField.setPromptText("예: 10320");

        HBox dayBox = new HBox(10);
        DayOfWeek[] days = {
                DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY,
                DayOfWeek.THURSDAY, DayOfWeek.FRIDAY, DayOfWeek.SATURDAY, DayOfWeek.SUNDAY
        };
        String[] labels = {"월", "화", "수", "목", "금", "토", "일"};
        for (int i = 0; i < days.length; i++) {
            CheckBox cb = new CheckBox(labels[i]);
            dayChecks.put(days[i], cb);
            dayBox.getChildren().add(cb);
        }

        sizeCombo.getItems().setAll(BusinessSize.values());
        sizeCombo.setConverter(new StringConverter<>() {
            @Override
            public String toString(BusinessSize s) {
                return s == null ? "" : s.label();
            }

            @Override
            public BusinessSize fromString(String str) {
                return null;
            }
        });
        sizeCombo.setValue(BusinessSize.FIVE_OR_MORE);

        int r = 0;
        form.add(new Label("근무지 이름"), 0, r);
        form.add(workplaceField, 1, r++);
        form.add(new Label("시급 (원)"), 0, r);
        form.add(wageField, 1, r++);
        form.add(new Label("계약 시작일"), 0, r);
        form.add(startPicker, 1, r++);
        form.add(new Label("계약 종료일"), 0, r);
        form.add(endPicker, 1, r++);
        form.add(new Label("근무 요일"), 0, r);
        form.add(dayBox, 1, r++);
        form.add(new Label("계약 출근 (HH:mm)"), 0, r);
        form.add(startTimeField, 1, r++);
        form.add(new Label("계약 퇴근 (HH:mm)"), 0, r);
        form.add(endTimeField, 1, r++);
        form.add(new Label("계약 휴게 (분)"), 0, r);
        form.add(breakField, 1, r++);
        form.add(new Label("수습 여부"), 0, r);
        form.add(new HBox(10, probationCheck, new Label("종료일:"), probationEndPicker), 1, r++);
        form.add(new Label("사업장 규모"), 0, r);
        form.add(sizeCombo, 1, r++);
        form.add(new Label("근로계약서"), 0, r);
        form.add(writtenCheck, 1, r++);

        Button saveBtn = new Button("저장");
        saveBtn.setDefaultButton(true);
        saveBtn.setStyle("-fx-font-weight: bold; -fx-padding: 10 20 10 20;");
        saveBtn.setOnAction(e -> save());

        view.getChildren().addAll(title, form, saveBtn);
    }

    private void save() {
        try {
            if (workplaceField.getText() == null || workplaceField.getText().isBlank()) {
                throw new IllegalArgumentException("근무지 이름을 입력해 주세요.");
            }
            int wage = FormatUtils.parseInt(wageField.getText(), "시급");
            if (wage <= 0) {
                throw new IllegalArgumentException("시급은 0보다 커야 합니다.");
            }
            if (startPicker.getValue() == null) {
                throw new IllegalArgumentException("계약 시작일을 선택해 주세요.");
            }
            Set<DayOfWeek> workDays = EnumSet.noneOf(DayOfWeek.class);
            for (Map.Entry<DayOfWeek, CheckBox> entry : dayChecks.entrySet()) {
                if (entry.getValue().isSelected()) {
                    workDays.add(entry.getKey());
                }
            }
            LocalTime sStart = FormatUtils.parseTime(startTimeField.getText());
            LocalTime sEnd = FormatUtils.parseTime(endTimeField.getText());
            int brk = FormatUtils.parseInt(breakField.getText(), "계약 휴게시간");
            boolean prob = probationCheck.isSelected();
            LocalDate probEnd = prob ? probationEndPicker.getValue() : null;

            Contract c = new Contract(
                    workplaceField.getText().trim(),
                    wage,
                    startPicker.getValue(),
                    endPicker.getValue(),
                    workDays,
                    sStart,
                    sEnd,
                    brk,
                    prob,
                    probEnd,
                    sizeCombo.getValue(),
                    writtenCheck.isSelected()
            );

            recordService.saveContract(c);
            new Alert(Alert.AlertType.INFORMATION, "근로 조건이 저장되었습니다.").showAndWait();
            if (onSaved != null) {
                onSaved.run();
            }
        } catch (ValidationException | IllegalArgumentException ex) {
            new Alert(Alert.AlertType.WARNING, ex.getMessage()).showAndWait();
        }
    }

    @Override
    public String title() {
        return "근로 조건 설정";
    }

    @Override
    public Node getView() {
        return view;
    }

    @Override
    public void refresh(YearMonth month) {
        recordService.getContract().ifPresentOrElse(c -> {
            workplaceField.setText(c.workplaceName());
            wageField.setText(String.valueOf(c.hourlyWage()));
            startPicker.setValue(c.startDate());
            endPicker.setValue(c.endDate());
            for (Map.Entry<DayOfWeek, CheckBox> entry : dayChecks.entrySet()) {
                entry.getValue().setSelected(c.workDays() != null && c.workDays().contains(entry.getKey()));
            }
            startTimeField.setText(FormatUtils.formatTime(c.scheduledStart()));
            endTimeField.setText(FormatUtils.formatTime(c.scheduledEnd()));
            breakField.setText(String.valueOf(c.scheduledBreakMinutes()));
            probationCheck.setSelected(c.probation());
            probationEndPicker.setValue(c.probationEndDate());
            sizeCombo.setValue(c.businessSize());
            writtenCheck.setSelected(c.writtenContract());
        }, () -> {
            workplaceField.clear();
            wageField.clear();
            writtenCheck.setSelected(false);
        });
    }
}