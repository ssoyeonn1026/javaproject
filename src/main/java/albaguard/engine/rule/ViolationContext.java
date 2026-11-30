package albaguard.engine.rule;

import albaguard.domain.Contract;
import albaguard.domain.Deduction;
import albaguard.domain.PayrollResult;
import albaguard.domain.ReceivedPay;
import albaguard.domain.WorkRecord;

import java.time.YearMonth;
import java.util.List;
import java.util.Optional;

/**
 * 위반 규칙에 넘기는 검사 재료.
 *
 * @param contract    근로 조건
 * @param month       검사 대상 월
 * @param records     해당 월의 근무 기록
 * @param deductions  해당 월의 공제 기록
 * @param receivedPay 해당 월에 입력한 받은 금액. 미입력이면 빈 Optional(받은 금액이 필요한 규칙은 건너뜀)
 * @param payroll     해당 월의 법정 급여 계산 결과
 */
public record ViolationContext(
        Contract contract,
        YearMonth month,
        List<WorkRecord> records,
        List<Deduction> deductions,
        Optional<ReceivedPay> receivedPay,
        PayrollResult payroll) {

    public ViolationContext {
        records = List.copyOf(records);
        deductions = List.copyOf(deductions);
    }
}
