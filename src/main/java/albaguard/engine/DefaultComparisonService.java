package albaguard.engine;

import albaguard.domain.ComparisonResult;
import albaguard.domain.Deduction;
import albaguard.domain.ItemDifference;
import albaguard.domain.PayItem;
import albaguard.domain.PayLine;
import albaguard.domain.PayrollResult;
import albaguard.domain.ReceivedPay;
import albaguard.service.ComparisonService;
import albaguard.service.PayrollService;
import albaguard.service.RecordService;

import java.time.YearMonth;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * ComparisonService 구현 (docs/CALC_RULES.md 5장).
 * <pre>
 * 세전 지급액 = 실제 입금액 + 세금·보험 공제액
 * 차액       = 법정 급여 합계 - 세전 지급액   (양수면 덜 받음)
 * 항목별 차액 = 법정 금액 - 명세서 항목 금액   (명세서 항목 미입력이면 비교하지 않음)
 * </pre>
 * 지각 벌금 같은 기타 공제(Deduction)는 세전 지급액에 더하지 않는다. 그래서 차액에 포함되고,
 * 합계는 deductionTotal로 따로 알려 준다.
 */
public class DefaultComparisonService implements ComparisonService {

    private final PayrollService payrollService;
    private final RecordService recordService;

    public DefaultComparisonService(PayrollService payrollService, RecordService recordService) {
        this.payrollService = payrollService;
        this.recordService = recordService;
    }

    @Override
    public Optional<ComparisonResult> compare(YearMonth month) {
        PayrollResult payroll = payrollService.calculate(month); // 근로 조건이 없으면 ValidationException
        Optional<ReceivedPay> received = recordService.getReceivedPay(month);
        if (received.isEmpty()) {
            return Optional.empty();
        }
        ReceivedPay pay = received.get();

        int grossReceived = pay.totalAmount() + pay.taxAndInsurance();
        int deductionTotal = recordService.getDeductions(month).stream().mapToInt(Deduction::amount).sum();

        return Optional.of(new ComparisonResult(
                month,
                payroll.total(),
                pay.totalAmount(),
                grossReceived,
                deductionTotal,
                payroll.total() - grossReceived,
                itemDifferences(payroll, pay)));
    }

    /** 법정 금액이 있거나 명세서에 적힌 항목마다 한 줄. 항목 순서는 PayItem 선언 순서. */
    private static List<ItemDifference> itemDifferences(PayrollResult payroll, ReceivedPay pay) {
        Map<PayItem, Integer> legal = new EnumMap<>(PayItem.class);
        for (PayLine line : payroll.lines()) {
            legal.merge(line.item(), line.amount(), Integer::sum);
        }

        List<ItemDifference> items = new ArrayList<>();
        for (PayItem item : PayItem.values()) {
            Integer receivedAmount = pay.breakdown().get(item);
            if (!legal.containsKey(item) && receivedAmount == null) {
                continue;
            }
            int legalAmount = legal.getOrDefault(item, 0);
            int difference = receivedAmount == null ? 0 : legalAmount - receivedAmount;
            items.add(new ItemDifference(item, legalAmount, receivedAmount, difference));
        }
        return items;
    }
}
