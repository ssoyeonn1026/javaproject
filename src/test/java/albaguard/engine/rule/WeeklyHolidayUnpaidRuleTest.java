package albaguard.engine.rule;

import albaguard.domain.PayItem;
import albaguard.domain.Violation;
import albaguard.domain.ViolationType;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static albaguard.engine.rule.ViolationTestSupport.contract;
import static albaguard.engine.rule.ViolationTestSupport.ctx;
import static albaguard.engine.rule.ViolationTestSupport.payroll;
import static albaguard.engine.rule.ViolationTestSupport.received;
import static albaguard.engine.rule.ViolationTestSupport.weeklyHoliday;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WeeklyHolidayUnpaidRuleTest {

    private static List<Violation> check(Optional<albaguard.domain.ReceivedPay> pay, int legal) {
        return new WeeklyHolidayUnpaidRule().check(
                ctx(contract(true), List.of(), List.of(), pay, payroll(weeklyHoliday(legal))));
    }

    @Test
    void 명세서_주휴수당이_0이면_법정_금액만큼_위반() {
        List<Violation> violations = check(Optional.of(received(Map.of(PayItem.WEEKLY_HOLIDAY, 0))), 148_608);

        assertEquals(1, violations.size());
        Violation v = violations.get(0);
        assertEquals(ViolationType.WEEKLY_HOLIDAY_UNPAID, v.type());
        assertNull(v.date());
        assertEquals(148_608, v.amount());
        assertEquals("법정 주휴수당 148,608원 중 0원만 받았습니다. (부족 148,608원)", v.message());
        assertEquals("근로기준법 제55조", v.legalBasis());
    }

    @Test
    void 일부만_받았으면_부족액이_금액() {
        List<Violation> violations = check(Optional.of(received(Map.of(PayItem.WEEKLY_HOLIDAY, 100_000))), 148_608);
        assertEquals(48_608, violations.get(0).amount());
    }

    @Test
    void 법정_금액_이상_받았으면_위반_없음() {
        assertTrue(check(Optional.of(received(Map.of(PayItem.WEEKLY_HOLIDAY, 148_608))), 148_608).isEmpty());
        assertTrue(check(Optional.of(received(Map.of(PayItem.WEEKLY_HOLIDAY, 150_000))), 148_608).isEmpty());
    }

    @Test
    void 받은_금액이_없거나_주휴수당_항목_입력이_없으면_건너뛴다() {
        assertTrue(check(Optional.empty(), 148_608).isEmpty());
        assertTrue(check(Optional.of(received(Map.of())), 148_608).isEmpty());
        assertTrue(check(Optional.of(received(Map.of(PayItem.BASE, 789_480))), 148_608).isEmpty());
    }

    @Test
    void 법정_주휴수당이_0이면_위반_없음() {
        assertTrue(check(Optional.of(received(Map.of(PayItem.WEEKLY_HOLIDAY, 0))), 0).isEmpty());
    }

    @Test
    void 법정_주휴수당_여러_줄은_합산해서_비교() {
        List<Violation> violations = new WeeklyHolidayUnpaidRule().check(ctx(contract(true), List.of(), List.of(),
                Optional.of(received(Map.of(PayItem.WEEKLY_HOLIDAY, 37_152))),
                payroll(weeklyHoliday(37_152), weeklyHoliday(37_152))));

        assertEquals(37_152, violations.get(0).amount());
    }
}
