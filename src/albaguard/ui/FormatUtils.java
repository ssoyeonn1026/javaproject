package albaguard.ui;

import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Locale;

public final class FormatUtils {

    private static final NumberFormat MONEY = NumberFormat.getNumberInstance(Locale.KOREA);
    private static final DateTimeFormatter MONTH_FMT = DateTimeFormatter.ofPattern("yyyy년 M월");
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter SHORT_DATE_FMT = DateTimeFormatter.ofPattern("M/d");
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");

    private FormatUtils() {
    }

    public static String won(int amount) {
        return MONEY.format(amount) + "원";
    }

    public static String signedWon(int amount) {
        if (amount > 0) {
            return "+" + won(amount);
        }
        if (amount < 0) {
            return "-" + won(Math.abs(amount));
        }
        return "0원";
    }

    public static String minutesToHourMinute(int totalMinutes) {
        String sign = totalMinutes < 0 ? "-" : "";
        int abs = Math.abs(totalMinutes);
        int h = abs / 60;
        int m = abs % 60;
        return m == 0 ? sign + h + "시간" : sign + h + "시간 " + m + "분";
    }

    public static String formatMonth(YearMonth month) {
        return month.format(MONTH_FMT);
    }

    public static String formatDate(LocalDate date) {
        return date == null ? "전체 월" : date.format(DATE_FMT);
    }

    public static String formatShortDate(LocalDate date) {
        return date == null ? "월 전체" : date.format(SHORT_DATE_FMT);
    }

    public static String formatTime(LocalTime time) {
        return time == null ? "" : time.format(TIME_FMT);
    }

    public static LocalTime parseTime(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("시간을 HH:mm 형식으로 입력해 주세요. (예: 18:00)");
        }
        try {
            return LocalTime.parse(raw.trim(), TIME_FMT);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("시간 형식이 올바르지 않습니다. (예: 09:00, 23:30)");
        }
    }

    public static int parseInt(String raw, String fieldName) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException(fieldName + "을(를) 입력해 주세요.");
        }
        try {
            return Integer.parseInt(raw.replace(",", "").trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(fieldName + "은(는) 숫자로 입력해 주세요.");
        }
    }
}