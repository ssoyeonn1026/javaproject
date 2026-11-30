package albaguard.ui;

import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public class AppState {

    private YearMonth currentMonth;
    private final List<Consumer<YearMonth>> listeners = new ArrayList<>();

    public AppState(YearMonth initialMonth) {
        this.currentMonth = initialMonth;
    }

    public YearMonth getCurrentMonth() {
        return currentMonth;
    }

    public void setCurrentMonth(YearMonth month) {
        if (month != null && !month.equals(currentMonth)) {
            currentMonth = month;
            for (Consumer<YearMonth> l : listeners) {
                l.accept(currentMonth);
            }
        }
    }

    public void previousMonth() {
        setCurrentMonth(currentMonth.minusMonths(1));
    }

    public void nextMonth() {
        setCurrentMonth(currentMonth.plusMonths(1));
    }

    public void onMonthChange(Consumer<YearMonth> listener) {
        listeners.add(listener);
    }
}