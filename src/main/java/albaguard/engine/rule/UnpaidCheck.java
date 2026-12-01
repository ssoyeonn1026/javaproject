package albaguard.engine.rule;

import albaguard.domain.PayItem;
import albaguard.domain.PayLine;
import albaguard.domain.ReceivedPay;
import albaguard.domain.Violation;
import albaguard.domain.ViolationType;

import java.util.Optional;

/**
 * 수당 항목 하나가 법정 금액보다 적게 지급됐는지 확인하는 공통 로직 (주휴수당·가산수당·휴업수당 미지급 규칙).
 * 받은 금액이나 명세서의 해당 항목이 입력되지 않았으면 판단할 수 없으므로 건너뛴다(총액 차액으로만 확인).
 */
final class UnpaidCheck {

    private UnpaidCheck() {
    }

    /**
     * 법정 금액이 0보다 큰데 명세서 금액이 그보다 적으면 위반을 돌려준다. 금액(amount)은 부족액, 날짜는 null.
     */
    static Optional<Violation> find(ViolationContext ctx, PayItem item, ViolationType type, String legalBasis) {
        Optional<ReceivedPay> received = ctx.receivedPay();
        if (received.isEmpty()) {
            return Optional.empty();
        }
        Integer receivedAmount = received.get().breakdown().get(item);
        if (receivedAmount == null) {
            return Optional.empty();
        }

        int legalAmount = ctx.payroll().lines().stream()
                .filter(line -> line.item() == item)
                .mapToInt(PayLine::amount)
                .sum();
        if (legalAmount <= 0 || receivedAmount >= legalAmount) {
            return Optional.empty();
        }

        int shortage = legalAmount - receivedAmount;
        String message = String.format("법정 %s %,d원 중 %,d원만 받았습니다. (부족 %,d원)",
                item.label(), legalAmount, receivedAmount, shortage);
        return Optional.of(new Violation(type, null, shortage, message, legalBasis));
    }
}
