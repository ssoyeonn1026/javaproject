package albaguard.service.fake2;

import albaguard.domain.PayItem;
import albaguard.domain.PayLine;
import albaguard.domain.PayrollResult;
import albaguard.service.PayrollService;
import java.time.YearMonth;
import java.util.List;

public class FakePayrollService implements PayrollService {

    @Override
    public PayrollResult calculate(YearMonth month) {
        List<PayLine> lines = List.of(
                new PayLine(PayItem.BASE, 789480, "76시간 30분 × 10,320원"),
                new PayLine(PayItem.WEEKLY_HOLIDAY, 148608, "월·수·금·토 주 18시간 근무 기준 주휴수당"),
                new PayLine(PayItem.NIGHT, 87720, "22:00~23:00 야간근로 가산수당 (5인 이상)")
        );
        return new PayrollResult(month, 4590, lines, 1025808);
    }
}