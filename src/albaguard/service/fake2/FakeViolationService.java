package albaguard.service.fake2;

import albaguard.domain.Violation;
import albaguard.domain.ViolationType;
import albaguard.service.ViolationService;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

public class FakeViolationService implements ViolationService {

    @Override
    public List<Violation> detect(YearMonth month) {
        LocalDate d2 = month.atDay(Math.min(2, month.lengthOfMonth()));
        LocalDate d14 = month.atDay(Math.min(14, month.lengthOfMonth()));
        return List.of(
                new Violation(
                        ViolationType.WEEKLY_HOLIDAY_UNPAID,
                        null,
                        148608,
                        "월·수·금·토 주 18시간 근무로 주휴수당 대상이지만 지급 내역이 없어요.",
                        "근로기준법 제55조"
                ),
                new Violation(
                        ViolationType.UNFAIR_DEDUCTION,
                        d14,
                        10000,
                        "지각 벌금 10,000원이 급여에서 공제됐어요.",
                        "근로기준법 제20조, 제43조"
                ),
                new Violation(
                        ViolationType.BREAK_TIME_SHORTAGE,
                        d2,
                        0,
                        "4시간 이상 근무에 휴게시간이 부족한 기록이 있어요.",
                        "근로기준법 제54조"
                )
        );
    }
}