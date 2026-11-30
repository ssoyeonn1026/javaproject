package albaguard.ui;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import javafx.scene.control.Control;
import javafx.scene.control.Label;
import javafx.scene.control.TextInputControl;

public final class InputValidator {
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");

    private InputValidator() {}

    public static void clearError(Control field, Label errorLabel) {
        field.getStyleClass().remove("field-error");
        if (errorLabel != null) {
            errorLabel.setText("");
            errorLabel.setVisible(false);
            errorLabel.setManaged(false);
        }
    }

    public static void showError(Control field, Label errorLabel, String message) {
        if (!field.getStyleClass().contains("field-error")) {
            field.getStyleClass().add("field-error");
        }
        if (errorLabel != null) {
            errorLabel.setText(message);
            errorLabel.setVisible(true);
            errorLabel.setManaged(true);
        }
    }

    public static boolean validateRequired(TextInputControl field, Label errorLabel, String labelName) {
        clearError(field, errorLabel);
        if (field.getText() == null || field.getText().trim().isEmpty()) {
            showError(field, errorLabel, labelName + "을(를) 입력해 주세요.");
            return false;
        }
        return true;
    }

    public static Integer parsePositiveInt(TextInputControl field, Label errorLabel, String labelName) {
        if (!validateRequired(field, errorLabel, labelName)) return null;
        try {
            int value = Integer.parseInt(field.getText().trim().replace(",", ""));
            if (value < 0) {
                showError(field, errorLabel, labelName + "은(는) 0 이상의 숫자여야 합니다.");
                return null;
            }
            return value;
        } catch (NumberFormatException e) {
            showError(field, errorLabel, labelName + "은(는) 숫자만 입력해 주세요.");
            return null;
        }
    }

    public static LocalTime parseHhMm(TextInputControl field, Label errorLabel, String labelName) {
        if (!validateRequired(field, errorLabel, labelName)) return null;
        String raw = field.getText().trim();
        if (!raw.matches("^([01]\\d|2[0-3]):[0-5]\\d$")) {
            showError(field, errorLabel, labelName + "은(는) HH:mm 형식(예: 09:00, 18:30)으로 입력해 주세요.");
            return null;
        }
        try {
            return LocalTime.parse(raw, TIME_FMT);
        } catch (DateTimeParseException e) {
            showError(field, errorLabel, "올바른 시간(00:00~23:59)을 입력해 주세요.");
            return null;
        }
    }
}