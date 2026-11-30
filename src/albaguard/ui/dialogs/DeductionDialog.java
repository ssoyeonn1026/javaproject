package albaguard.ui.dialogs;

import albaguard.domain.Deduction;
import albaguard.ui.FormatUtils;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;
import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;

public class DeductionDialog extends Dialog<Deduction> {

    public DeductionDialog(LocalDate defaultDate) {
        setTitle("공제 기록 추가");
        setHeaderText("날짜, 공제 금액, 사유를 입력해 주세요.");

        ButtonType saveType = new ButtonType("추가", ButtonBar.ButtonData.OK_DONE);
        getDialogPane().getButtonTypes().addAll(saveType, ButtonType.CANCEL);

        DatePicker datePicker = new DatePicker(defaultDate);
        TextField amountField = new TextField();
        amountField.setPromptText("예: 10000");
        TextField reasonField = new TextField();
        reasonField.setPromptText("예: 지각 벌금");

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(16));
        grid.add(new Label("날짜"), 0, 0);
        grid.add(datePicker, 1, 0);
        grid.add(new Label("공제 금액 (원)"), 0, 1);
        grid.add(amountField, 1, 1);
        grid.add(new Label("사유"), 0, 2);
        grid.add(reasonField, 1, 2);
        getDialogPane().setContent(grid);

        getDialogPane().lookupButton(saveType).addEventFilter(ActionEvent.ACTION, event -> {
            try {
                if (datePicker.getValue() == null) {
                    throw new IllegalArgumentException("날짜를 선택해 주세요.");
                }
                int amt = FormatUtils.parseInt(amountField.getText(), "공제 금액");
                if (amt <= 0) {
                    throw new IllegalArgumentException("공제 금액은 0보다 커야 합니다.");
                }
                if (reasonField.getText() == null || reasonField.getText().isBlank()) {
                    throw new IllegalArgumentException("사유를 입력해 주세요.");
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
            int amt = FormatUtils.parseInt(amountField.getText(), "공제 금액");
            return new Deduction(
                    UUID.randomUUID().toString(),
                    datePicker.getValue(),
                    amt,
                    reasonField.getText().trim()
            );
        });
    }

    public Optional<Deduction> showAndGetDeduction() {
        return showAndWait();
    }
}