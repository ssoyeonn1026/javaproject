package albaguard.service.fake2;

import albaguard.domain.ComparisonResult;
import albaguard.domain.ItemDifference;
import albaguard.domain.PayItem;
import albaguard.service.ComparisonService;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;

public class FakeComparisonService implements ComparisonService {

    @Override
    public Optional<ComparisonResult> compare(YearMonth month) {
        List<ItemDifference> items = List.of(
                new ItemDifference(PayItem.BASE, 789480, 789480, 0),
                new ItemDifference(PayItem.WEEKLY_HOLIDAY, 148608, 0, 148608),
                new ItemDifference(PayItem.NIGHT, 87720, 77720, 10000)
        );
        return Optional.of(new ComparisonResult(
                month,
                1025808,   // 법정 급여 합계
                838590,    // 실제 입금액
                867200,    // 세전 지급액 = 입금액 838,590 + 세금·보험 28,610
                10000,     // 기타 공제 합계
                158608,    // 차액 = 법정 합계 - 세전 지급액
                items
        ));
    }
}