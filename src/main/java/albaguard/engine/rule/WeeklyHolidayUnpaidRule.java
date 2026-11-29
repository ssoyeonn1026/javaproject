package albaguard.engine.rule;

import albaguard.domain.PayItem;
import albaguard.domain.PayLine;
import albaguard.domain.ReceivedPay;
import albaguard.domain.Violation;
import albaguard.domain.ViolationType;

import java.util.List;
import java.util.Optional;

/**
 * V3 주휴수당 미지급 (근로기준법 제55조): 법정 주휴수당이 0보다 큰데 명세서의 주휴수당이 법정 금액보다 적으면 위반.
 * 받은 금액이나 명세서 주휴수당 항목이 입력되지 않았으면 판단할 수 없으므로 건너뛴다(총액 차액으로만 확인).
 * 금액(amount)은 법정 금액에서 받은 금액을 뺀 부족액이다.
 */
public class WeeklyHolidayUnpaidRule implements ViolationRule {

    @Override
    public List<Violation> check(ViolationContext ctx) {
        Optional<ReceivedPay> received = ctx.receivedPay();
        if (received.isEmpty()) {
            return List.of();
        }
        Integer receivedAmount = received.get().breakdown().get(PayItem.WEEKLY_HOLIDAY);
        if (receivedAmount == null) {
            return List.of();
        }

        int legalAmount = ctx.payroll().lines().stream()
                .filter(line -> line.item() == PayItem.WEEKLY_HOLIDAY)
                .mapToInt(PayLine::amount)
                .sum();
        if (legalAmount <= 0 || receivedAmount >= legalAmount) {
            return List.of();
        }

        int shortage = legalAmount - receivedAmount;
        String message = String.format("법정 주휴수당 %,d원 중 %,d원만 받았습니다. (부족 %,d원)",
                legalAmount, receivedAmount, shortage);
        return List.of(new Violation(ViolationType.WEEKLY_HOLIDAY_UNPAID, null, shortage, message,
                "근로기준법 제55조"));
    }
}
