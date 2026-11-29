package albaguard.engine.rule;

import albaguard.domain.Contract;
import albaguard.domain.Violation;
import albaguard.domain.ViolationType;
import albaguard.engine.MinimumWageTable;

import java.time.LocalDate;
import java.util.List;
import java.util.OptionalInt;

/**
 * V1 최저임금 미달 (최저임금법 제6조): 시급이 해당 연도 최저임금보다 낮으면 위반.
 * 수습 감액 요건(ProbationReduction)을 충족하는 달은 최저임금의 90%를 기준으로 한다.
 * <ul>
 *   <li>계약 기간 밖의 달, 최저임금 표에 없는 연도는 판단할 수 없어 건너뛴다.</li>
 *   <li>감액 허용 여부는 그 달의 마지막 날(계약 종료일이 더 빠르면 종료일) 기준이다.
 *       마지막 날에 감액이 허용되면 그 달 전체가 허용된다.</li>
 *   <li>금액(amount)은 (기준 시급 - 실제 시급) × 그 달 총 근무 시간으로 계산한 부족액이다.</li>
 * </ul>
 */
public class MinimumWageRule implements ViolationRule {

    @Override
    public List<Violation> check(ViolationContext ctx) {
        Contract contract = ctx.contract();
        LocalDate monthStart = ctx.month().atDay(1);
        LocalDate monthEnd = ctx.month().atEndOfMonth();
        if (contract.startDate().isAfter(monthEnd)
                || (contract.endDate() != null && contract.endDate().isBefore(monthStart))) {
            return List.of();
        }

        OptionalInt minimumWage = MinimumWageTable.findWage(ctx.month().getYear());
        if (minimumWage.isEmpty()) {
            return List.of();
        }

        LocalDate judgeDate = contract.endDate() != null && contract.endDate().isBefore(monthEnd)
                ? contract.endDate() : monthEnd;
        boolean reduced = ProbationReduction.isAllowedOn(contract, judgeDate);
        int legalMinimum = minimumWage.getAsInt();
        int required = reduced ? (legalMinimum * 90 + 99) / 100 : legalMinimum; // 90%는 올림

        int wage = contract.hourlyWage();
        if (wage >= required) {
            return List.of();
        }

        int amount = (int) (((long) (required - wage) * ctx.payroll().totalWorkMinutes() * 2 + 60) / 120);
        String message;
        String legalBasis;
        if (reduced) {
            message = String.format("수습 중이라도 시급 %,d원이 최저임금의 90%%(%,d원)보다 낮습니다.", wage, required);
            legalBasis = "최저임금법 제5조 제2항, 제6조";
        } else {
            message = String.format("시급 %,d원이 %d년 최저임금 %,d원보다 낮습니다.", wage, ctx.month().getYear(), required);
            legalBasis = "최저임금법 제6조";
        }
        return List.of(new Violation(ViolationType.MINIMUM_WAGE, null, amount, message, legalBasis));
    }
}
