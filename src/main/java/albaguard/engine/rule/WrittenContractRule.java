package albaguard.engine.rule;

import albaguard.domain.Violation;
import albaguard.domain.ViolationType;

import java.util.List;

/**
 * V8 근로계약서 미작성 (근로기준법 제17조, 기간제법 제17조): 근로계약서를 작성·교부받지 않았다고 입력했으면 위반.
 * 작성 여부만 확인하며, 계약 기간 밖의 달은 건너뛴다. 월 전체에 해당하므로 날짜는 null, 금액은 0이다.
 */
public class WrittenContractRule implements ViolationRule {

    @Override
    public List<Violation> check(ViolationContext ctx) {
        if (ctx.contract().writtenContract() || !ContractPeriod.overlaps(ctx.contract(), ctx.month())) {
            return List.of();
        }
        return List.of(new Violation(ViolationType.NO_WRITTEN_CONTRACT, null, 0,
                "근로계약서를 작성·교부받지 않았습니다. 근로일과 근로일별 근로시간을 포함해 서면으로 받아야 합니다.",
                "근로기준법 제17조, 기간제법 제17조"));
    }
}
