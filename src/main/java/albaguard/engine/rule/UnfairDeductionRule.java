package albaguard.engine.rule;

import albaguard.domain.Deduction;
import albaguard.domain.Violation;
import albaguard.domain.ViolationType;

import java.util.ArrayList;
import java.util.List;

/**
 * V7 부당 공제 (근로기준법 제20조, 제43조): 기타 공제(Deduction) 기록 한 건당 위반 의심 한 건.
 * 정액 지각 벌금은 위약예정으로 무효이고, 근거 없는 공제는 임금 전액 지급 원칙에 어긋난다.
 * 단정하지 않고 "위반 의심"으로 표시한다.
 */
public class UnfairDeductionRule implements ViolationRule {

    @Override
    public List<Violation> check(ViolationContext ctx) {
        List<Violation> violations = new ArrayList<>();
        for (Deduction d : ctx.deductions()) {
            String reason = d.reason() == null || d.reason().isBlank() ? "사유 미기재" : d.reason();
            String message = String.format("'%s' 명목으로 %,d원이 공제되었습니다. 임금 전액 지급 원칙에 어긋나는 위반 의심 사항입니다.",
                    reason, d.amount());
            violations.add(new Violation(ViolationType.UNFAIR_DEDUCTION, d.date(), d.amount(), message,
                    "근로기준법 제20조, 제43조"));
        }
        return violations;
    }
}
