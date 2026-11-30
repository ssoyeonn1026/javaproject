package albaguard.engine.rule;

import albaguard.domain.PayItem;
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
import static org.junit.jupiter.api.Assertions.assertTrue;

class ShutdownAllowanceUnpaidRuleTest {

    private static List<Violation> check(int legal, Optional<ReceivedPay> pay) {
        return new ShutdownAllowanceUnpaidRule().check(ctx(contract(true), List.of(), List.of(), pay,
                payroll(line(PayItem.SHUTDOWN_ALLOWANCE, legal))));
    }

    @Test
    void 법정_휴업수당이_있는데_안_받았으면_위반() {
        List<Violation> violations = check(14_448, Optional.of(received(Map.of(PayItem.SHUTDOWN_ALLOWANCE, 0))));

        assertEquals(1, violations.size());
        Violation v = violations.get(0);
        assertEquals(ViolationType.SHUTDOWN_ALLOWANCE_UNPAID, v.type());
        assertEquals(14_448, v.amount());
        assertEquals("법정 휴업수당 14,448원 중 0원만 받았습니다. (부족 14,448원)", v.message());
        assertEquals("근로기준법 제46조", v.legalBasis());
    }

    @Test
    void 일부만_받았으면_부족액만_위반() {
        assertEquals(4_448,
                check(14_448, Optional.of(received(Map.of(PayItem.SHUTDOWN_ALLOWANCE, 10_000)))).get(0).amount());
    }

    @Test
    void 법정_금액_이상_받았거나_법정_휴업수당이_없으면_위반_없음() {
        assertTrue(check(14_448, Optional.of(received(Map.of(PayItem.SHUTDOWN_ALLOWANCE, 14_448)))).isEmpty());
        assertTrue(check(0, Optional.of(received(Map.of(PayItem.SHUTDOWN_ALLOWANCE, 0)))).isEmpty());
    }

    @Test
    void 받은_금액이나_휴업수당_항목_입력이_없으면_건너뛴다() {
        assertTrue(check(14_448, Optional.empty()).isEmpty());
        assertTrue(check(14_448, Optional.of(received(Map.of()))).isEmpty());
        assertTrue(check(14_448, Optional.of(received(Map.of(PayItem.BASE, 789_480)))).isEmpty());
    }
}
