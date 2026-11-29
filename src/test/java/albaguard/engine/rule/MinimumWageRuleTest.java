package albaguard.engine.rule;

import albaguard.domain.BusinessSize;
import albaguard.domain.Contract;
import albaguard.domain.PayrollResult;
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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MinimumWageRuleTest {

    private static final YearMonth NOV = YearMonth.of(2026, 11);
    private static final LocalDate START = LocalDate.of(2026, 11, 2);

    private static Contract contract(int wage, LocalDate start, LocalDate end, boolean probation,
                                     LocalDate probationEnd) {
        return new Contract("편의점", wage, start, end, Set.of(DayOfWeek.MONDAY),
                LocalTime.of(18, 0), LocalTime.of(23, 0), 30, probation, probationEnd,
                BusinessSize.FIVE_OR_MORE, true);
    }

    private static Contract plain(int wage) {
        return contract(wage, LocalDate.of(2026, 9, 1), null, false, null);
    }

    private static List<Violation> check(Contract c, YearMonth month) {
        PayrollResult payroll = new PayrollResult(month, 4_590, List.of(), 0);
        return new MinimumWageRule().check(
                new ViolationContext(c, month, List.of(), List.of(), Optional.empty(), payroll));
    }

    @Test
    void 시급_10000원은_2026년_최저임금_미달_1건() {
        List<Violation> violations = check(plain(10_000), NOV);

        assertEquals(1, violations.size());
        Violation v = violations.get(0);
        assertEquals(ViolationType.MINIMUM_WAGE, v.type());
        assertNull(v.date());
        assertEquals(24_480, v.amount()); // (10,320 - 10,000) × 4,590분 ÷ 60
        assertEquals("시급 10,000원이 2026년 최저임금 10,320원보다 낮습니다.", v.message());
        assertEquals("최저임금법 제6조", v.legalBasis());
    }

    @Test
    void 시급_10320원은_위반_없음() {
        assertTrue(check(plain(10_320), NOV).isEmpty());
        assertTrue(check(plain(12_000), NOV).isEmpty());
    }

    @Test
    void 연도별_최저임금_기준으로_판단() {
        // 10,320원은 2026년에는 적법하지만 2027년(10,700원)에는 미달
        assertTrue(check(plain(10_320), YearMonth.of(2026, 12)).isEmpty());
        assertEquals(1, check(plain(10_320), YearMonth.of(2027, 1)).size());
    }

    @Test
    void 최저임금_표에_없는_연도는_건너뛴다() {
        assertTrue(check(plain(5_000), YearMonth.of(2028, 1)).isEmpty());
    }

    @Test
    void 계약_기간_밖의_달은_건너뛴다() {
        Contract notStarted = contract(10_000, LocalDate.of(2026, 12, 1), null, false, null);
        Contract ended = contract(10_000, LocalDate.of(2026, 1, 1), LocalDate.of(2026, 10, 31), false, null);

        assertTrue(check(notStarted, NOV).isEmpty());
        assertTrue(check(ended, NOV).isEmpty());
    }

    @Test
    void 수습_중_1년_이상_계약_3개월_이내는_90퍼센트까지_허용() {
        Contract c = contract(9_300, START, null, true, LocalDate.of(2027, 1, 31));

        assertTrue(check(c, NOV).isEmpty()); // 9,300 ≥ 10,320 × 90% = 9,288
    }

    @Test
    void 수습_중이라도_90퍼센트_미만이면_위반() {
        Contract c = contract(9_200, START, null, true, LocalDate.of(2027, 1, 31));

        List<Violation> violations = check(c, NOV);

        assertEquals(1, violations.size());
        assertEquals("수습 중이라도 시급 9,200원이 최저임금의 90%(9,288원)보다 낮습니다.", violations.get(0).message());
        assertEquals("최저임금법 제5조 제2항, 제6조", violations.get(0).legalBasis());
        assertEquals(6_732, violations.get(0).amount()); // (9,288 - 9,200) × 4,590분 ÷ 60
    }

    @Test
    void 수습_시작_3개월이_지나면_감액_불가라_100퍼센트_기준() {
        // 시작 2026-11-02 → 3개월 한도 2027-02-02. 2027년 3월은 한도 이후
        Contract c = contract(9_700, START, null, true, null);

        assertEquals(1, check(c, YearMonth.of(2027, 3)).size()); // 9,700 < 10,700
    }

    @Test
    void 계약_기간_1년_미만이면_수습이어도_감액_불가() {
        Contract c = contract(9_500, START, LocalDate.of(2027, 4, 30), true, LocalDate.of(2027, 1, 31));

        assertEquals(1, check(c, NOV).size());
    }

    @Test
    void 수습이_아니면_90퍼센트_기준을_쓰지_않는다() {
        assertEquals(1, check(plain(9_500), NOV).size());
    }
}
