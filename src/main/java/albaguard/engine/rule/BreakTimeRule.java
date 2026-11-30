package albaguard.engine.rule;

import albaguard.domain.Violation;
import albaguard.domain.ViolationType;
import albaguard.domain.WorkRecord;
import albaguard.engine.WorkTime;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * V5 휴게시간 부족 (근로기준법 제54조): 하루 실근로 4시간 이상인데 휴게 30분 미만,
 * 8시간 이상인데 60분 미만이면 그 날짜의 위반. 같은 날 여러 건은 실근로 분과 휴게 분을 각각 합쳐 판단한다.
 * 휴일 근무 기록도 대상이며, 금액과는 무관해 amount는 0이다.
 */
public class BreakTimeRule implements ViolationRule {

    private static final int FOUR_HOURS = 4 * 60;
    private static final int EIGHT_HOURS = 8 * 60;

    @Override
    public List<Violation> check(ViolationContext ctx) {
        Map<LocalDate, int[]> byDate = new TreeMap<>(); // [실근로 분, 휴게 분]
        for (WorkRecord r : ctx.records()) {
            int[] sums = byDate.computeIfAbsent(r.date(), d -> new int[2]);
            sums[0] += WorkTime.workMinutes(r);
            sums[1] += r.breakMinutes();
        }

        List<Violation> violations = new ArrayList<>();
        for (Map.Entry<LocalDate, int[]> day : byDate.entrySet()) {
            int worked = day.getValue()[0];
            int breakMinutes = day.getValue()[1];
            int required = worked >= EIGHT_HOURS ? 60 : worked >= FOUR_HOURS ? 30 : 0;
            if (breakMinutes < required) {
                String message = String.format("%s 실근로 %s에 휴게시간이 %d분입니다. %d분 이상 필요합니다.",
                        day.getKey(), PayFormat.duration(worked), breakMinutes, required);
                violations.add(new Violation(ViolationType.BREAK_TIME_SHORTAGE, day.getKey(), 0, message,
                        "근로기준법 제54조"));
            }
        }
        return violations;
    }
}
