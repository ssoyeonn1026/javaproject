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
                1025808,
                867200,
                10000,
                158608,
                items
        ));
    }
}