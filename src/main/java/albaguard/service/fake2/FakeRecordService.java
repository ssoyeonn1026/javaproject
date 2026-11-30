package albaguard.service.fake2;

import albaguard.domain.BusinessSize;
import albaguard.domain.Contract;
import albaguard.domain.Deduction;
import albaguard.domain.EarlyLeaveReason;
import albaguard.domain.PayItem;
import albaguard.domain.ReceivedPay;
import albaguard.domain.WorkRecord;
import albaguard.service.RecordService;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public class FakeRecordService implements RecordService {

    private Contract contract;
    private final List<WorkRecord> records = new ArrayList<>();
    private final List<Deduction> deductions = new ArrayList<>();
    private final Map<YearMonth, ReceivedPay> receivedPays = new HashMap<>();

    public FakeRecordService() {
        this.contract = new Contract(
                "행복 편의점",
                10320,
                LocalDate.of(2026, 1, 1),
                null,
                Set.of(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY, DayOfWeek.SATURDAY),
                LocalTime.of(18, 0),
                LocalTime.of(23, 0),
                30,
                false,
                null,
                BusinessSize.FIVE_OR_MORE,
                true
        );

        YearMonth nov = YearMonth.of(2026, 11);
        for (int day = 1; day <= nov.lengthOfMonth(); day++) {
            LocalDate date = nov.atDay(day);
            DayOfWeek dow = date.getDayOfWeek();
            if (dow == DayOfWeek.MONDAY || dow == DayOfWeek.WEDNESDAY
                    || dow == DayOfWeek.FRIDAY || dow == DayOfWeek.SATURDAY) {
                LocalTime in = (day == 14) ? LocalTime.of(18, 15) : LocalTime.of(18, 0);
                int breakMin = (day == 2) ? 0 : 30;
                String memo = (day == 14) ? "15분 지각" : (day == 2) ? "휴게 미부여" : dow.name() + " 근무";
                records.add(new WorkRecord(
                        UUID.randomUUID().toString(),
                        date,
                        in,
                        LocalTime.of(23, 0),
                        breakMin,
                        false,
                        EarlyLeaveReason.NONE,
                        memo
                ));
            }
        }

        deductions.add(new Deduction(
                UUID.randomUUID().toString(),
                nov.atDay(14),
                10000,
                "지각 벌금"
        ));

        Map<PayItem, Integer> breakdown = new EnumMap<>(PayItem.class);
        breakdown.put(PayItem.BASE, 789480);
        breakdown.put(PayItem.WEEKLY_HOLIDAY, 0);
        breakdown.put(PayItem.NIGHT, 77720);
        receivedPays.put(nov, new ReceivedPay(nov, 838590, 28610, breakdown));
    }

    @Override
    public Optional<Contract> getContract() {
        return Optional.ofNullable(contract);
    }

    @Override
    public void saveContract(Contract contract) {
        this.contract = contract;
    }

    @Override
    public List<WorkRecord> getRecords(YearMonth month) {
        return records.stream()
                .filter(r -> YearMonth.from(r.date()).equals(month))
                .sorted(Comparator.comparing(WorkRecord::date).thenComparing(WorkRecord::clockIn))
                .toList();
    }

    @Override
    public void addRecord(WorkRecord record) {
        String id = (record.id() == null || record.id().isBlank()) ? UUID.randomUUID().toString() : record.id();
        records.add(new WorkRecord(
                id,
                record.date(),
                record.clockIn(),
                record.clockOut(),
                record.breakMinutes(),
                record.holiday(),
                record.earlyLeaveReason(),
                record.memo()
        ));
    }

    @Override
    public void updateRecord(WorkRecord record) {
        for (int i = 0; i < records.size(); i++) {
            if (records.get(i).id().equals(record.id())) {
                records.set(i, record);
                return;
            }
        }
    }

    @Override
    public void deleteRecord(String id) {
        records.removeIf(r -> r.id().equals(id));
    }

    @Override
    public List<Deduction> getDeductions(YearMonth month) {
        return deductions.stream()
                .filter(d -> YearMonth.from(d.date()).equals(month))
                .sorted(Comparator.comparing(Deduction::date))
                .toList();
    }

    @Override
    public void addDeduction(Deduction deduction) {
        String id = (deduction.id() == null || deduction.id().isBlank()) ? UUID.randomUUID().toString() : deduction.id();
        deductions.add(new Deduction(id, deduction.date(), deduction.amount(), deduction.reason()));
    }

    @Override
    public void deleteDeduction(String id) {
        deductions.removeIf(d -> d.id().equals(id));
    }

    @Override
    public Optional<ReceivedPay> getReceivedPay(YearMonth month) {
        return Optional.ofNullable(receivedPays.get(month));
    }

    @Override
    public void saveReceivedPay(ReceivedPay receivedPay) {
        receivedPays.put(receivedPay.month(), receivedPay);
    }
}