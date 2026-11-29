package albaguard.engine.rule;

import albaguard.domain.PayItem;
import albaguard.domain.PayrollResult;
import albaguard.domain.ReceivedPay;
import albaguard.domain.Violation;
import albaguard.domain.ViolationType;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static albaguard.engine.rule.ViolationTestSupport.contract;
import static albaguard.engine.rule.ViolationTestSupport.ctx;
import static albaguard.engine.rule.ViolationTestSupport.line;
import static albaguard.engine.rule.ViolationTestSupport.payroll;
import static albaguard.engine.rule.ViolationTestSupport.received;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PremiumUnpaidRuleTest {

    private static List<Violation> check(PayrollResult payroll, Optional<ReceivedPay> pay) {
        return new PremiumUnpaidRule().check(ctx(contract(true), List.of(), List.of(), pay, payroll));
    }

    @Test
    void 야간수당을_안_받았으면_법정_금액만큼_위반() {
        List<Violation> violations = check(payroll(line(PayItem.NIGHT, 87_720)),
                Optional.of(received(Map.of(PayItem.NIGHT, 0))));

        assertEquals(1, violations.size());
        Violation v = violations.get(0);
        assertEquals(ViolationType.PREMIUM_UNPAID, v.type());
        assertNull(v.date());
        assertEquals(87_720, v.amount());
        assertEquals("법정 야간근로수당 87,720원 중 0원만 받았습니다. (부족 87,720원)", v.message());
        assertEquals("근로기준법 제56조", v.legalBasis());
    }

    @Test
    void 항목마다_따로_위반이고_초과근로는_기간제법_근거() {
        List<Violation> violations = check(
                payroll(line(PayItem.PART_TIME_OVERTIME, 5_160), line(PayItem.OVERTIME, 10_000),
                        line(PayItem.HOLIDAY, 20_000), line(PayItem.NIGHT, 30_000)),
                Optional.of(received(Map.of(PayItem.PART_TIME_OVERTIME, 0, PayItem.OVERTIME, 4_000,
                        PayItem.HOLIDAY, 20_000, PayItem.NIGHT, 0))));

        assertEquals(3, violations.size()); // 휴일수당은 법정 금액만큼 받아 제외
        assertEquals("기간제법 제6조 제3항", violations.get(0).legalBasis());
        assertEquals(5_160, violations.get(0).amount());
        assertEquals(6_000, violations.get(1).amount());
        assertEquals(30_000, violations.get(2).amount());
    }

    @Test
    void 법정_금액_이상_받았으면_위반_없음() {
        assertTrue(check(payroll(line(PayItem.NIGHT, 87_720)),
                Optional.of(received(Map.of(PayItem.NIGHT, 87_720)))).isEmpty());
    }

    @Test
    void 받은_금액이나_항목_입력이_없으면_건너뛴다() {
        PayrollResult payroll = payroll(line(PayItem.NIGHT, 87_720), line(PayItem.OVERTIME, 10_000));

        assertTrue(check(payroll, Optional.empty()).isEmpty());
        assertTrue(check(payroll, Optional.of(received(Map.of()))).isEmpty());
        // 야간수당만 입력하고 연장수당 항목이 없으면 연장수당은 건너뛴다
        assertEquals(1, check(payroll, Optional.of(received(Map.of(PayItem.NIGHT, 0)))).size());
    }

    @Test
    void 법정_가산수당이_없으면_위반_없음() {
        assertTrue(check(payroll(line(PayItem.BASE, 789_480)),
                Optional.of(received(Map.of(PayItem.NIGHT, 0)))).isEmpty());
    }

    @Test
    void 가산수당이_아닌_항목은_검사하지_않는다() {
        assertTrue(check(payroll(line(PayItem.WEEKLY_HOLIDAY, 148_608), line(PayItem.SHUTDOWN_ALLOWANCE, 14_448)),
                Optional.of(received(Map.of(PayItem.WEEKLY_HOLIDAY, 0, PayItem.SHUTDOWN_ALLOWANCE, 0)))).isEmpty());
    }
}
