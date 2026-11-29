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
}
