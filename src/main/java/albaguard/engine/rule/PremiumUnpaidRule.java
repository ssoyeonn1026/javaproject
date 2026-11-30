package albaguard.engine.rule;

import albaguard.domain.PayItem;
import albaguard.domain.Violation;
import albaguard.domain.ViolationType;

import java.util.ArrayList;
import java.util.List;

/**
 * V4 가산수당 미지급 (근로기준법 제56조, 기간제법 제6조): 초과근로·연장·야간·휴일 수당마다 법정 금액이
 * 명세서 금액보다 크면 항목별로 위반 한 건. 명세서에 해당 항목이 없으면 그 항목은 건너뛴다.
 * 5인 미만 사업장은 가산수당 자체가 없으므로 RuleSets가 이 규칙을 5인 이상에만 넣는다.
 */
public class PremiumUnpaidRule implements ViolationRule {

    @Override
    public List<Violation> check(ViolationContext ctx) {
        List<Violation> violations = new ArrayList<>();
        for (PayItem item : List.of(PayItem.PART_TIME_OVERTIME, PayItem.OVERTIME, PayItem.HOLIDAY, PayItem.NIGHT)) {
            String basis = item == PayItem.PART_TIME_OVERTIME ? "기간제법 제6조 제3항" : "근로기준법 제56조";
            UnpaidCheck.find(ctx, item, ViolationType.PREMIUM_UNPAID, basis).ifPresent(violations::add);
        }
        return violations;
    }
}
