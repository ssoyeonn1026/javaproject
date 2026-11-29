package albaguard.engine;

import albaguard.domain.BusinessSize;
import albaguard.engine.rule.BasePayRule;
import albaguard.engine.rule.BreakTimeRule;
import albaguard.engine.rule.HolidayPayRule;
import albaguard.engine.rule.MinimumWageRule;
import albaguard.engine.rule.NightPayRule;
import albaguard.engine.rule.OvertimePayRule;
import albaguard.engine.rule.PartTimeOvertimeRule;
import albaguard.engine.rule.PremiumUnpaidRule;
import albaguard.engine.rule.PayRule;
import albaguard.engine.rule.ProbationRule;
import albaguard.engine.rule.ShutdownAllowanceRule;
import albaguard.engine.rule.ShutdownAllowanceUnpaidRule;
import albaguard.engine.rule.UnfairDeductionRule;
import albaguard.engine.rule.ViolationRule;
import albaguard.engine.rule.WeeklyHolidayUnpaidRule;
import albaguard.engine.rule.WrittenContractRule;
import albaguard.engine.rule.WeeklyHolidayPayRule;

import java.util.List;

/**
 * 사업장 규모에 맞는 규칙 목록을 고른다 (docs/CALC_RULES.md 3장).
 * 새 규칙은 클래스를 만든 뒤 여기에 등록한다.
 */
public final class RuleSets {

    private RuleSets() {
    }

    /**
     * 수당 계산 규칙 목록. 5인 미만은 기본급·주휴수당 2개, 5인 이상은 초과근로·연장·휴일·야간·휴업수당을
     * 포함한 7개 전부.
     */
    public static List<PayRule> payRules(BusinessSize size) {
        if (size == BusinessSize.FIVE_OR_MORE) {
            return List.of(
                    new BasePayRule(),
                    new WeeklyHolidayPayRule(),
                    new PartTimeOvertimeRule(),
                    new OvertimePayRule(),
                    new HolidayPayRule(),
                    new NightPayRule(),
                    new ShutdownAllowanceRule());
        }
        return List.of(new BasePayRule(), new WeeklyHolidayPayRule());
    }

    /**
     * 위반 검사 규칙 목록 (V1~V8 순서). 5인 미만에는 가산수당·휴업수당이 없으므로
     * 가산수당 미지급(V4), 휴업수당 미지급(V6) 규칙을 뺀 6개, 5인 이상은 8개 전부.
     */
    public static List<ViolationRule> violationRules(BusinessSize size) {
        if (size == BusinessSize.FIVE_OR_MORE) {
            return List.of(
                    new MinimumWageRule(),
                    new ProbationRule(),
                    new WeeklyHolidayUnpaidRule(),
                    new PremiumUnpaidRule(),
                    new BreakTimeRule(),
                    new ShutdownAllowanceUnpaidRule(),
                    new UnfairDeductionRule(),
                    new WrittenContractRule());
        }
        return List.of(
                new MinimumWageRule(),
                new ProbationRule(),
                new WeeklyHolidayUnpaidRule(),
                new BreakTimeRule(),
                new UnfairDeductionRule(),
                new WrittenContractRule());
    }
}
