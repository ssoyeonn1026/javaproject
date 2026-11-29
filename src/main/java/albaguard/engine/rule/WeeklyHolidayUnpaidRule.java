package albaguard.engine.rule;

import albaguard.domain.PayItem;
import albaguard.domain.Violation;
import albaguard.domain.ViolationType;

import java.util.List;

/**
 * V3 주휴수당 미지급 (근로기준법 제55조): 법정 주휴수당이 0보다 큰데 명세서의 주휴수당이 법정 금액보다 적으면 위반.
 * 받은 금액이나 명세서 주휴수당 항목이 입력되지 않았으면 건너뛴다. 금액(amount)은 부족액이다.
 */
public class WeeklyHolidayUnpaidRule implements ViolationRule {

    @Override
    public List<Violation> check(ViolationContext ctx) {
        return UnpaidCheck.find(ctx, PayItem.WEEKLY_HOLIDAY, ViolationType.WEEKLY_HOLIDAY_UNPAID, "근로기준법 제55조")
                .stream().toList();
    }
}
