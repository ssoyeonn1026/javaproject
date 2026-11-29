package albaguard.engine.rule;

import albaguard.domain.Violation;
import albaguard.domain.ViolationType;
import albaguard.domain.WorkRecord;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static albaguard.engine.rule.ViolationTestSupport.contract;
import static albaguard.engine.rule.ViolationTestSupport.ctx;
import static albaguard.engine.rule.ViolationTestSupport.payroll;
import static albaguard.engine.rule.ViolationTestSupport.record;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BreakTimeRuleTest {

    private static final LocalDate D1 = LocalDate.of(2026, 11, 2);
    private static final LocalDate D2 = LocalDate.of(2026, 11, 3);

    private static List<Violation> check(WorkRecord... records) {
        return new BreakTimeRule().check(
                ctx(contract(true), List.of(records), List.of(), Optional.empty(), payroll()));
    }

    @Test
    void 실근로_5시간에_휴게_20분이면_날짜별_위반() {
        // 09:00~14:20, 휴게 20분 → 실근로 300분
        List<Violation> violations = check(record("a", D1, "09:00", "14:20", 20));

        assertEquals(1, violations.size());
        Violation v = violations.get(0);
        assertEquals(ViolationType.BREAK_TIME_SHORTAGE, v.type());
        assertEquals(D1, v.date());
        assertEquals(0, v.amount());
        assertEquals("2026-11-02 실근로 5시간에 휴게시간이 20분입니다. 30분 이상 필요합니다.", v.message());
        assertEquals("근로기준법 제54조", v.legalBasis());
    }

    @Test
    void 실근로_4시간_이상은_휴게_30분이면_적법() {
        assertTrue(check(record("a", D1, "09:00", "14:30", 30)).isEmpty()); // 실근로 300분
        assertTrue(check(record("b", D1, "09:00", "13:30", 30)).isEmpty()); // 실근로 240분
    }

    @Test
    void 실근로_4시간_미만은_휴게가_없어도_적법() {
        assertTrue(check(record("a", D1, "09:00", "12:59", 0)).isEmpty()); // 실근로 239분
        assertTrue(check(record("b", D1, "09:00", "10:00", 0)).isEmpty()); // 실근로 60분
        // 4시간(240분)이 되는 순간부터는 휴게가 필요하다
        assertEquals(1, check(record("c", D2, "09:00", "13:00", 0)).size());
    }

    @Test
    void 실근로_8시간_이상은_휴게_60분_미만이면_위반() {
        // 09:00~18:00, 휴게 30분 → 실근로 510분 → 60분 필요
        List<Violation> violations = check(record("a", D1, "09:00", "18:00", 30));
        assertEquals(1, violations.size());
        assertTrue(violations.get(0).message().contains("60분 이상 필요"));

        assertTrue(check(record("b", D1, "09:00", "18:00", 60)).isEmpty()); // 실근로 480분, 휴게 60분
    }

    @Test
    void 같은_날_여러_건은_합산해서_판단() {
        // 09:00~12:00(180분, 휴게 0) + 13:00~15:00(120분, 휴게 30분 → 90분): 실근로 270분, 휴게 30분 → 적법
        assertTrue(check(record("a", D1, "09:00", "12:00", 0), record("b", D1, "13:00", "15:00", 30)).isEmpty());
        // 휴게 0분이면 위반
        assertEquals(1, check(record("a", D1, "09:00", "12:00", 0), record("b", D1, "13:00", "15:00", 0)).size());
    }

    @Test
    void 날짜마다_따로_위반이고_날짜순() {
        List<Violation> violations = check(
                record("b", D2, "09:00", "15:00", 0), record("a", D1, "09:00", "15:00", 0));

        assertEquals(List.of(D1, D2), violations.stream().map(Violation::date).toList());
    }

    @Test
    void 근무_기록이_없으면_위반_없음() {
        assertTrue(check().isEmpty());
    }
}
