package albaguard.engine.rule;

import albaguard.domain.Deduction;
import albaguard.domain.Violation;
import albaguard.domain.ViolationType;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static albaguard.engine.rule.ViolationTestSupport.contract;
import static albaguard.engine.rule.ViolationTestSupport.ctx;
import static albaguard.engine.rule.ViolationTestSupport.payroll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UnfairDeductionRuleTest {

    private static List<Violation> check(Deduction... deductions) {
        return new UnfairDeductionRule().check(
                ctx(contract(true), List.of(), List.of(deductions), Optional.empty(), payroll()));
    }

    @Test
    void 공제_기록_하나당_위반_하나() {
        List<Violation> violations = check(
                new Deduction("d1", LocalDate.of(2026, 11, 10), 10_000, "지각 벌금"),
                new Deduction("d2", LocalDate.of(2026, 11, 20), 30_000, "유니폼비"));

        assertEquals(2, violations.size());
        Violation first = violations.get(0);
        assertEquals(ViolationType.UNFAIR_DEDUCTION, first.type());
        assertEquals(LocalDate.of(2026, 11, 10), first.date());
        assertEquals(10_000, first.amount());
        assertEquals("'지각 벌금' 명목으로 10,000원이 공제되었습니다. 임금 전액 지급 원칙에 어긋나는 위반 의심 사항입니다.",
                first.message());
        assertEquals("근로기준법 제20조, 제43조", first.legalBasis());
        assertEquals(30_000, violations.get(1).amount());
    }

    @Test
    void 공제_기록이_없으면_위반_없음() {
        assertTrue(check().isEmpty());
    }

    @Test
    void 사유가_비어_있어도_위반으로_표시() {
        List<Violation> violations = check(new Deduction("d1", LocalDate.of(2026, 11, 10), 5_000, " "));

        assertTrue(violations.get(0).message().startsWith("'사유 미기재' 명목으로"));
    }
}
