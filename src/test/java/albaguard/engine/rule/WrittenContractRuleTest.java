package albaguard.engine.rule;

import albaguard.domain.Contract;
import albaguard.domain.Violation;
import albaguard.domain.ViolationType;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;

import static albaguard.engine.rule.ViolationTestSupport.NOV;
import static albaguard.engine.rule.ViolationTestSupport.contract;
import static albaguard.engine.rule.ViolationTestSupport.payroll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WrittenContractRuleTest {

    private static List<Violation> check(Contract c, YearMonth month) {
        return new WrittenContractRule().check(
                new ViolationContext(c, month, List.of(), List.of(), Optional.empty(), payroll()));
    }

    @Test
    void 근로계약서를_작성하지_않았으면_위반() {
        List<Violation> violations = check(contract(false), NOV);

        assertEquals(1, violations.size());
        Violation v = violations.get(0);
        assertEquals(ViolationType.NO_WRITTEN_CONTRACT, v.type());
        assertNull(v.date());
        assertEquals(0, v.amount());
        assertEquals("근로기준법 제17조, 기간제법 제17조", v.legalBasis());
    }

    @Test
    void 작성했으면_위반_없음() {
        assertTrue(check(contract(true), NOV).isEmpty());
    }

    @Test
    void 계약_기간_밖의_달은_건너뛴다() {
        // 계약 시작 2026-09-01
        assertTrue(check(contract(false), YearMonth.of(2026, 8)).isEmpty());
        assertEquals(1, check(contract(false), YearMonth.of(2026, 9)).size());

        Contract ended = new Contract("편의점", 10_320, LocalDate.of(2026, 9, 1), LocalDate.of(2026, 10, 31),
                contract(false).workDays(), contract(false).scheduledStart(), contract(false).scheduledEnd(), 30,
                false, null, contract(false).businessSize(), false);
        assertEquals(1, check(ended, YearMonth.of(2026, 10)).size());
        assertTrue(check(ended, NOV).isEmpty());
    }
}
