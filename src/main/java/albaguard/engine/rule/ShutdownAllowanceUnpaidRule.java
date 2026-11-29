package albaguard.engine.rule;

import albaguard.domain.PayItem;
import albaguard.domain.Violation;
import albaguard.domain.ViolationType;

import java.util.List;

/**
 * V6 휴업수당 미지급 (근로기준법 제46조): 고용주 지시 조기 퇴근으로 법정 휴업수당이 생겼는데 명세서의 휴업수당이
 * 법정 금액보다 적으면 위반. 명세서 항목이 입력되지 않았으면 건너뛴다.
 * 5인 미만 사업장에는 휴업수당이 없으므로 RuleSets가 이 규칙을 5인 이상에만 넣는다.
 */
public class ShutdownAllowanceUnpaidRule implements ViolationRule {

    @Override
    public List<Violation> check(ViolationContext ctx) {
        return UnpaidCheck.find(ctx, PayItem.SHUTDOWN_ALLOWANCE, ViolationType.SHUTDOWN_ALLOWANCE_UNPAID,
                "근로기준법 제46조").stream().toList();
    }
}
