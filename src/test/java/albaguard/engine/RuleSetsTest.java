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
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RuleSetsTest {

    private static List<Class<?>> classesOf(List<PayRule> rules) {
        return rules.stream().<Class<?>>map(Object::getClass).toList();
    }

    @Test
    void 오인_미만은_기본급과_주휴수당만() {
        assertEquals(List.of(BasePayRule.class, WeeklyHolidayPayRule.class),
                classesOf(RuleSets.payRules(BusinessSize.UNDER_FIVE)));
    }

    @Test
    void 오인_이상은_7개_전부() {
        assertEquals(List.of(BasePayRule.class, WeeklyHolidayPayRule.class, PartTimeOvertimeRule.class,
                        OvertimePayRule.class, HolidayPayRule.class, NightPayRule.class,
                        ShutdownAllowanceRule.class),
                classesOf(RuleSets.payRules(BusinessSize.FIVE_OR_MORE)));
    }

    private static List<Class<?>> violationClassesOf(BusinessSize size) {
        return RuleSets.violationRules(size).stream().<Class<?>>map(ViolationRule::getClass).toList();
    }

    @Test
    void 위반_규칙_5인_미만은_가산수당과_휴업수당_미지급을_뺀_6개() {
        assertEquals(List.of(MinimumWageRule.class, ProbationRule.class, WeeklyHolidayUnpaidRule.class,
                        BreakTimeRule.class, UnfairDeductionRule.class, WrittenContractRule.class),
                violationClassesOf(BusinessSize.UNDER_FIVE));
    }

    @Test
    void 위반_규칙_5인_이상은_8개_전부() {
        assertEquals(List.of(MinimumWageRule.class, ProbationRule.class, WeeklyHolidayUnpaidRule.class,
                        PremiumUnpaidRule.class, BreakTimeRule.class, ShutdownAllowanceUnpaidRule.class,
                        UnfairDeductionRule.class, WrittenContractRule.class),
                violationClassesOf(BusinessSize.FIVE_OR_MORE));
    }
}
