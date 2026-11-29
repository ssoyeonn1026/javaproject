package albaguard.engine.rule;

import albaguard.domain.Contract;
import albaguard.domain.Violation;
import albaguard.domain.ViolationType;
import albaguard.engine.MinimumWageTable;

import java.util.List;
import java.util.OptionalInt;

/**
 * V2 수습 감액 위반 (최저임금법 제5조 제2항): 수습 중 시급이 최저임금보다 낮은데 감액이 허용되지 않는
 * 조건(계약 기간 1년 미만, 수습 시작 후 3개월 초과, 수습 기간 종료)이면 위반.
 * 감액이 허용되는 경우에는 시급이 90% 미만이어도 이 규칙은 위반을 내지 않는다. 그 경우는 MinimumWageRule(V1)이
 * "수습 중이라도 90%보다 낮다"는 메시지와 부족액으로 이미 알리므로 중복을 피하기 위해서다.
 * 계약 기간 밖의 달, 최저임금 표에 없는 연도는 건너뛴다. 최저임금 미달 자체는 V1이 별도로 알리므로
 * 이 규칙의 금액(amount)은 0이고, 안내 문구에 단순노무 업무 종사자는 감액할 수 없다는 점을 덧붙인다.
 */
public class ProbationRule implements ViolationRule {

    private static final String BASIS = "최저임금법 제5조 제2항";
    private static final String NOTICE = " 단순노무 업무 종사자는 수습 기간이어도 감액할 수 없습니다.";

    @Override
    public List<Violation> check(ViolationContext ctx) {
        Contract contract = ctx.contract();
        if (!contract.probation() || !ContractPeriod.overlaps(contract, ctx.month())) {
            return List.of();
        }
        OptionalInt minimumWage = MinimumWageTable.findWage(ctx.month().getYear());
        if (minimumWage.isEmpty() || contract.hourlyWage() >= minimumWage.getAsInt()) {
            return List.of();
        }

        int wage = contract.hourlyWage();
        int legalMinimum = minimumWage.getAsInt();
        var denied = ProbationReduction.deniedReason(contract, ContractPeriod.judgeDate(contract, ctx.month()));
        if (denied.isEmpty()) {
            return List.of(); // 감액이 허용되는 달의 90% 미만은 V1이 알린다
        }
        String message = String.format("%s 최저임금(%,d원)보다 낮게 감액할 수 없는데 시급이 %,d원입니다.%s",
                denied.get(), legalMinimum, wage, NOTICE);
        return List.of(new Violation(ViolationType.PROBATION_REDUCTION, null, 0, message, BASIS));
    }
}
