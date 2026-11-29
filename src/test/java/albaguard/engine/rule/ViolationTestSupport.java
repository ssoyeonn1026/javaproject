package albaguard.engine.rule;

import albaguard.domain.BusinessSize;
import albaguard.domain.Contract;
import albaguard.domain.Deduction;
import albaguard.domain.EarlyLeaveReason;
import albaguard.domain.PayItem;
import albaguard.domain.PayLine;
import albaguard.domain.PayrollResult;
import albaguard.domain.ReceivedPay;
import albaguard.domain.WorkRecord;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/** 위반 규칙 테스트가 같이 쓰는 데이터 생성 도우미. */
final class ViolationTestSupport {

    static final YearMonth NOV = YearMonth.of(2026, 11);

    private ViolationTestSupport() {
    }

    static Contract contract(boolean writtenContract) {
        return new Contract("편의점", 10_320, LocalDate.of(2026, 9, 1), null, Set.of(DayOfWeek.MONDAY),
                LocalTime.of(18, 0), LocalTime.of(23, 0), 30, false, null,
                BusinessSize.FIVE_OR_MORE, writtenContract);
    }

    static WorkRecord record(String id, LocalDate date, String in, String out, int breakMinutes) {
        return new WorkRecord(id, date, LocalTime.parse(in), LocalTime.parse(out), breakMinutes, false,
                EarlyLeaveReason.NONE, "");
    }

    static PayrollResult payroll(PayLine... lines) {
        List<PayLine> list = List.of(lines);
        return new PayrollResult(NOV, 0, list, list.stream().mapToInt(PayLine::amount).sum());
    }

    static PayLine weeklyHoliday(int amount) {
        return new PayLine(PayItem.WEEKLY_HOLIDAY, amount, "주휴");
    }

    static PayLine line(PayItem item, int amount) {
        return new PayLine(item, amount, item.label());
    }

    static ReceivedPay received(Map<PayItem, Integer> breakdown) {
        return new ReceivedPay(NOV, 800_000, 0, breakdown);
    }

    static ViolationContext ctx(Contract contract, List<WorkRecord> records, List<Deduction> deductions,
                                Optional<ReceivedPay> receivedPay, PayrollResult payroll) {
        return new ViolationContext(contract, NOV, records, deductions, receivedPay, payroll);
    }
}
