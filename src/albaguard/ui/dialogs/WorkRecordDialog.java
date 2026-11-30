package albaguard.ui.dialogs;

import albaguard.domain.EarlyLeaveReason;
import albaguard.domain.WorkRecord;
import albaguard.ui.FormatUtils;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Optional;
import java.util.UUID;
import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.util.StringConverter;

public class WorkRecordDialog extends Dialog<WorkRecord> {

    public WorkRecordDialog(LocalDate defaultDate, WorkRecord existing) {
        setTitle(existing == null ? "근무 기록 추가" : "근무 기록 수정");
        setHeaderText("출퇴근 시각(HH:mm), 휴게시간, 메모를 입력해 주세요.");

        ButtonType saveType = new ButtonType("저장", ButtonBar.ButtonData.OK_DONE);
        getDialogPane().getButtonTypes().addAll(saveType, ButtonType.CANCEL);

        DatePicker datePicker = new DatePicker(existing != null ? existing.date() : defaultDate);
        TextField inField = new TextField(existing != null ? FormatUtils.formatTime(existing.clockIn()) : "18:00");
        TextField outField = new TextField(existing != null ? FormatUtils.formatTime(existing.clockOut()) : "23:00");
        TextField breakField = new TextField(existing != null ? String.valueOf(existing.breakMinutes()) : "30");
        CheckBox holidayCheck = new CheckBox("휴일 근무");
        holidayCheck.setSelected(existing != null && existing.holiday());

        ComboBox<EarlyLeaveReason> reasonCombo = new ComboBox<>();
        reasonCombo.getItems().setAll(EarlyLeaveReason.values());
        reasonCombo.setConverter(new StringConverter<>() {
            @Override
            public String toString(EarlyLeaveReason item) {
                return item == null ? "" : item.label();
            }

            @Override
            public EarlyLeaveReason fromString(String s) {
                return null;
            }
        });
        reasonCombo.setValue(existing != null ? existing.earlyLeaveReason() : EarlyLeaveReason.NONE);

        TextField memoField = new TextField(existing != null && existing.memo() != null ? existing.memo() : "");
        memoField.setPromptText("메모");

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(16));
        grid.add(new Label("날짜"), 0, 0);
        grid.add(datePicker, 1, 0);
        grid.add(new Label("출근 (HH:mm)"), 0, 1);
        grid.add(inField, 1, 1);
        grid.add(new Label("퇴근 (HH:mm)"), 0, 2);
        grid.add(outField, 1, 2);
        grid.add(new Label("휴게시간 (분)"), 0, 3);
        grid.add(breakField, 1, 3);
        grid.add(new Label("휴일 여부"), 0, 4);
        grid.add(holidayCheck, 1, 4);
        grid.add(new Label("조기 퇴근 사유"), 0, 5);
        grid.add(reasonCombo, 1, 5);
        grid.add(new Label("메모"), 0, 6);
        grid.add(memoField, 1, 6);
        getDialogPane().setContent(grid);

        getDialogPane().lookupButton(saveType).addEventFilter(ActionEvent.ACTION, event -> {
            try {
                if (datePicker.getValue() == null) {
                    throw new IllegalArgumentException("날짜를 선택해 주세요.");
                }
                FormatUtils.parseTime(inField.getText());
                FormatUtils.parseTime(outField.getText());
                int brk = FormatUtils.parseInt(breakField.getText(), "휴게시간");
                if (brk < 0) {
                    throw new IllegalArgumentException("휴게시간은 0 이상이어야 합니다.");
                }
            } catch (IllegalArgumentException ex) {
                event.consume();
                new Alert(Alert.AlertType.WARNING, ex.getMessage()).showAndWait();
            }
        });

        setResultConverter(btn -> {
            if (btn != saveType) {
                return null;
            }
            String id = existing != null ? existing.id() : UUID.randomUUID().toString();
            LocalDate d = datePicker.getValue();
            LocalTime in = FormatUtils.parseTime(inField.getText());
            LocalTime out = FormatUtils.parseTime(outField.getText());
            int brk = FormatUtils.parseInt(breakField.getText(), "휴게시간");
            EarlyLeaveReason reason = reasonCombo.getValue() != null ? reasonCombo.getValue() : EarlyLeaveReason.NONE;
            String memo = memoField.getText() == null ? "" : memoField.getText().trim();
            return new WorkRecord(id, d, in, out, brk, holidayCheck.isSelected(), reason, memo);
        });
    }

    public Optional<WorkRecord> showAndGetRecord() {
        return showAndWait();
    }
}