package albaguard.engine;

import albaguard.domain.BusinessSize;
import albaguard.domain.ComparisonResult;
import albaguard.domain.Contract;
import albaguard.domain.Deduction;
import albaguard.domain.EarlyLeaveReason;
import albaguard.domain.ItemDifference;
import albaguard.domain.PayItem;
import albaguard.domain.ReceivedPay;
import albaguard.domain.WorkRecord;
import albaguard.service.ValidationException;
import albaguard.storage.JsonRecordService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DefaultComparisonServiceTest {

    private static final YearMonth NOV = YearMonth.of(2026, 11);
    private static final Set<DayOfWeek> MON_WED_FRI_SAT =
            Set.of(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY, DayOfWeek.SATURDAY);

    @TempDir
    Path dir;

    private JsonRecordService records;
    private DefaultComparisonService service;

    @BeforeEach
    void setUp() {
        records = new JsonRecordService(dir.resolve("albaguard.json"));
        service = new DefaultComparisonService(new DefaultPayrollService(records), records);
    }

    /** 설계도 예시: 월·수·금·토 18~23시, 5인 이상, 11월 계약일 17일 개근 → 법정 합계 1,025,808원. */
    private void designExample() {
        records.saveContract(new Contract("편의점", 10_320, LocalDate.of(2026, 11, 2), null, MON_WED_FRI_SAT,
                LocalTime.of(18, 0), LocalTime.of(23, 0), 30, false, null, BusinessSize.FIVE_OR_MORE, true));
        for (LocalDate d = LocalDate.of(2026, 11, 1); !d.isAfter(LocalDate.of(2026, 11, 30)); d = d.plusDays(1)) {
            if (MON_WED_FRI_SAT.contains(d.getDayOfWeek())) {
                records.addRecord(new WorkRecord("r-" + d, d, LocalTime.of(18, 0), LocalTime.of(23, 0), 30,
                        false, EarlyLeaveReason.NONE, ""));
            }
        }
    }

    private static ItemDifference item(ComparisonResult result, PayItem item) {
        return result.items().stream().filter(i -> i.item() == item).findFirst().orElseThrow();
    }

    @Test
    void 법정_1025808_입금_838590_세금보험_28610이면_세전_867200_차액_158608() {
        designExample();
        records.addDeduction(new Deduction("d1", LocalDate.of(2026, 11, 10), 10_000, "지각 벌금"));
        records.saveReceivedPay(new ReceivedPay(NOV, 838_590, 28_610, Map.of()));

        ComparisonResult result = service.compare(NOV).orElseThrow();

        assertEquals(NOV, result.month());
        assertEquals(1_025_808, result.legalTotal());
        assertEquals(838_590, result.receivedTotal());
        assertEquals(867_200, result.grossReceived());
        assertEquals(10_000, result.deductionTotal());
        assertEquals(158_608, result.difference());
    }

    @Test
    void 명세서_항목이_없으면_항목별_받은_금액은_null이고_차액은_0() {
        designExample();
        records.saveReceivedPay(new ReceivedPay(NOV, 838_590, 28_610, Map.of()));

        ComparisonResult result = service.compare(NOV).orElseThrow();

        assertEquals(List.of(PayItem.BASE, PayItem.WEEKLY_HOLIDAY, PayItem.NIGHT),
                result.items().stream().map(ItemDifference::item).toList());
        ItemDifference base = item(result, PayItem.BASE);
        assertEquals(789_480, base.legalAmount());
        assertNull(base.receivedAmount());
        assertEquals(0, base.difference());
    }

    @Test
    void 명세서에_주휴수당_0이면_주휴_항목_차액_148608() {
        designExample();
        records.saveReceivedPay(new ReceivedPay(NOV, 838_590, 28_610,
                Map.of(PayItem.BASE, 789_480, PayItem.WEEKLY_HOLIDAY, 0, PayItem.NIGHT, 87_720)));

        ComparisonResult result = service.compare(NOV).orElseThrow();

        ItemDifference weekly = item(result, PayItem.WEEKLY_HOLIDAY);
        assertEquals(148_608, weekly.legalAmount());
        assertEquals(0, weekly.receivedAmount());
        assertEquals(148_608, weekly.difference());
        assertEquals(0, item(result, PayItem.BASE).difference());
        assertEquals(0, item(result, PayItem.NIGHT).difference());
    }

    @Test
    void 명세서에만_있고_법정_금액이_없는_항목도_비교에_포함() {
        designExample();
        records.saveReceivedPay(new ReceivedPay(NOV, 838_590, 28_610, Map.of(PayItem.HOLIDAY, 5_000)));

        ItemDifference holiday = item(service.compare(NOV).orElseThrow(), PayItem.HOLIDAY);

        assertEquals(0, holiday.legalAmount());
        assertEquals(5_000, holiday.receivedAmount());
        assertEquals(-5_000, holiday.difference());
    }

    @Test
    void 법정_금액보다_더_받으면_차액이_음수() {
        designExample();
        records.saveReceivedPay(new ReceivedPay(NOV, 1_100_000, 0, Map.of()));

        assertEquals(-74_192, service.compare(NOV).orElseThrow().difference());
    }

    @Test
    void 세금_보험_공제는_차액에서_제외되고_기타_공제는_포함() {
        designExample();
        // 법정 합계를 그대로 받았지만 기타 공제 10,000원이 빠진 경우
        records.addDeduction(new Deduction("d1", LocalDate.of(2026, 11, 10), 10_000, "지각 벌금"));
        records.saveReceivedPay(new ReceivedPay(NOV, 988_208, 27_600, Map.of()));

        ComparisonResult result = service.compare(NOV).orElseThrow();

        assertEquals(1_015_808, result.grossReceived());
        assertEquals(10_000, result.difference()); // 기타 공제만큼 덜 받음
        assertEquals(10_000, result.deductionTotal());
    }

    @Test
    void 받은_금액_미입력이면_빈_Optional() {
        designExample();
        assertTrue(service.compare(NOV).isEmpty());
    }

    @Test
    void 다른_달_공제는_합계에_넣지_않는다() {
        designExample();
        records.addDeduction(new Deduction("d1", LocalDate.of(2026, 12, 1), 7_000, "유니폼비"));
        records.saveReceivedPay(new ReceivedPay(NOV, 838_590, 28_610, Map.of()));

        assertEquals(0, service.compare(NOV).orElseThrow().deductionTotal());
    }

    @Test
    void 근로_조건이_없으면_예외() {
        records.saveReceivedPay(new ReceivedPay(NOV, 100_000, 0, Map.of()));
        assertThrows(ValidationException.class, () -> service.compare(NOV));
    }
}
