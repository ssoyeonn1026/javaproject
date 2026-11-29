package albaguard.engine;

import albaguard.domain.BusinessSize;
import albaguard.domain.Contract;
import albaguard.domain.EarlyLeaveReason;
import albaguard.domain.Violation;
import albaguard.domain.ViolationType;
import albaguard.domain.WorkRecord;
import albaguard.service.ValidationException;
import albaguard.storage.JsonRecordService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.YearMonth;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DefaultViolationServiceTest {

    private static final YearMonth NOV = YearMonth.of(2026, 11);

    @TempDir
    Path dir;

    private JsonRecordService records;
    private DefaultViolationService service;

    @BeforeEach
    void setUp() {
        records = new JsonRecordService(dir.resolve("albaguard.json"));
        DefaultPayrollService payroll = new DefaultPayrollService(records);
        service = new DefaultViolationService(payroll, records);
    }

    private void contractWithWage(int wage) {
        records.saveContract(new Contract("편의점", wage, LocalDate.of(2026, 9, 1), null,
                Set.of(DayOfWeek.MONDAY), LocalTime.of(18, 0), LocalTime.of(23, 0), 30,
                false, null, BusinessSize.FIVE_OR_MORE, true));
        records.addRecord(new WorkRecord("r1", LocalDate.of(2026, 11, 2), LocalTime.of(18, 0),
                LocalTime.of(23, 0), 30, false, EarlyLeaveReason.NONE, ""));
    }

    @Test
    void 시급이_최저임금_미만이면_위반_1건() {
        contractWithWage(10_000);

        List<Violation> violations = service.detect(NOV);

        assertEquals(1, violations.size());
        assertEquals(ViolationType.MINIMUM_WAGE, violations.get(0).type());
        assertEquals(1_440, violations.get(0).amount()); // 320원 × 270분 ÷ 60
    }

    @Test
    void 시급이_최저임금_이상이면_위반_없음() {
        contractWithWage(10_320);

        assertTrue(service.detect(NOV).isEmpty());
    }

    @Test
    void 근로_조건이_없으면_예외() {
        assertThrows(ValidationException.class, () -> service.detect(NOV));
    }

    @Test
    void 받은_금액_명세서와_공제가_있으면_해당_규칙의_위반도_함께_나온다() {
        contractWithWage(10_320);
        records.addDeduction(new albaguard.domain.Deduction("d1", LocalDate.of(2026, 11, 10), 10_000, "지각 벌금"));
        // 월요일 하나만 근무하는 계약이라 주휴수당 대상이 아니므로 야간수당(60분 × 5,160)만 법정 금액이 있다
        records.saveReceivedPay(new albaguard.domain.ReceivedPay(NOV, 100_000, 0,
                java.util.Map.of(albaguard.domain.PayItem.NIGHT, 0)));

        List<Violation> violations = service.detect(NOV);

        assertEquals(List.of(ViolationType.PREMIUM_UNPAID, ViolationType.UNFAIR_DEDUCTION),
                violations.stream().map(Violation::type).toList());
    }

    @Test
    void 수습_감액이_허용되는데_90퍼센트_미만이면_최저임금_위반만_1건() {
        // 수습 중, 기간 없는 계약, 시작 후 3개월 이내(2026-11-02 시작, 11월): 90% 기준은 9,288원
        records.saveContract(new Contract("편의점", 9_200, LocalDate.of(2026, 11, 2), null,
                Set.of(DayOfWeek.MONDAY), LocalTime.of(18, 0), LocalTime.of(23, 0), 30,
                true, LocalDate.of(2027, 1, 31), BusinessSize.FIVE_OR_MORE, true));
        records.addRecord(new WorkRecord("r1", LocalDate.of(2026, 11, 2), LocalTime.of(18, 0),
                LocalTime.of(23, 0), 30, false, EarlyLeaveReason.NONE, ""));

        List<Violation> violations = service.detect(NOV);

        assertEquals(1, violations.size());
        assertEquals(ViolationType.MINIMUM_WAGE, violations.get(0).type());
        assertEquals("수습 중이라도 시급 9,200원이 최저임금의 90%(9,288원)보다 낮습니다.", violations.get(0).message());
        assertEquals(396, violations.get(0).amount()); // (9,288 - 9,200) × 270분 ÷ 60
    }
}
