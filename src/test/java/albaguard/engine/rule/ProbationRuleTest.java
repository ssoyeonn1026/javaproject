package albaguard.engine.rule;

import albaguard.domain.BusinessSize;
import albaguard.domain.Contract;
import albaguard.domain.Violation;
import albaguard.domain.ViolationType;
import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static albaguard.engine.rule.ViolationTestSupport.payroll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProbationRuleTest {

    private static final YearMonth NOV = YearMonth.of(2026, 11);
    private static final LocalDate START = LocalDate.of(2026, 11, 2);

    private static Contract contract(int wage, LocalDate start, LocalDate end, boolean probation,
                                     LocalDate probationEnd) {
        return new Contract("편의점", wage, start, end, Set.of(DayOfWeek.MONDAY),
                LocalTime.of(18, 0), LocalTime.of(23, 0), 30, probation, probationEnd,
                BusinessSize.FIVE_OR_MORE, true);
    }

    private static List<Violation> check(Contract c, YearMonth month) {
        return new ProbationRule().check(
                new ViolationContext(c, month, List.of(), List.of(), Optional.empty(), payroll()));
    }

    @Test
    void 감액이_허용되는_달은_90퍼센트_이상이든_미만이든_위반을_내지_않는다() {
        // 수습 중, 기간 없는 계약, 시작 후 3개월 이내: 90%는 10,320 × 90% = 9,288
        // 90% 미만(9,200)은 MinimumWageRule(V1)이 알리므로 이 규칙은 중복해서 내지 않는다
        Contract above = contract(9_300, START, null, true, LocalDate.of(2027, 1, 31));
        Contract below = contract(9_200, START, null, true, LocalDate.of(2027, 1, 31));

        assertTrue(check(above, NOV).isEmpty());
        assertTrue(check(below, NOV).isEmpty());
    }

    @Test
    void 계약_기간이_1년_미만이면_감액_불가() {
        List<Violation> violations = check(
                contract(9_500, START, LocalDate.of(2027, 4, 30), true, LocalDate.of(2027, 1, 31)), NOV);

        assertEquals(1, violations.size());
        Violation v = violations.get(0);
        assertEquals(ViolationType.PROBATION_REDUCTION, v.type());
        assertNull(v.date());
        assertEquals(0, v.amount());
        assertEquals("계약 기간이 1년 미만이라서 최저임금(10,320원)보다 낮게 감액할 수 없는데 시급이 9,500원입니다."
                + " 단순노무 업무 종사자는 수습 기간이어도 감액할 수 없습니다.", v.message());
        assertEquals("최저임금법 제5조 제2항", v.legalBasis());
    }

    @Test
    void 수습_시작_3개월이_지나면_감액_불가() {
        // 시작 2026-11-02 → 한도 2027-02-02. 2027년 3월 최저임금 10,700원
        List<Violation> violations = check(contract(10_000, START, null, true, null), YearMonth.of(2027, 3));

        assertEquals(1, violations.size());
        assertTrue(violations.get(0).message().startsWith("수습 시작 후 3개월이 지나서 최저임금(10,700원)보다"));
    }

    @Test
    void 수습_종료일이_지난_뒤에는_감액_불가() {
        Contract c = contract(9_500, LocalDate.of(2026, 9, 1), null, true, LocalDate.of(2026, 10, 31));

        List<Violation> violations = check(c, NOV);

        assertEquals(1, violations.size());
        assertTrue(violations.get(0).message().startsWith("수습 기간이 끝나서"));
    }

    @Test
    void 시급이_최저임금_이상이면_감액이_없으므로_위반_없음() {
        assertTrue(check(contract(10_320, START, LocalDate.of(2027, 4, 30), true, null), NOV).isEmpty());
    }

    @Test
    void 수습이_아니면_이_규칙의_대상이_아니다() {
        assertTrue(check(contract(9_000, START, null, false, null), NOV).isEmpty());
    }

    @Test
    void 계약_기간_밖의_달과_최저임금_표에_없는_연도는_건너뛴다() {
        assertTrue(check(contract(9_000, START, null, true, null), YearMonth.of(2026, 10)).isEmpty());
        assertTrue(check(contract(9_000, START, null, true, null), YearMonth.of(2028, 1)).isEmpty());
    }
}
