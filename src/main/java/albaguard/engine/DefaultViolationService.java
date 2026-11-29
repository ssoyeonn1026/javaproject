package albaguard.engine;

import albaguard.domain.Contract;
import albaguard.domain.PayrollResult;
import albaguard.domain.Violation;
import albaguard.engine.rule.ViolationContext;
import albaguard.engine.rule.ViolationRule;
import albaguard.service.PayrollService;
import albaguard.service.RecordService;
import albaguard.service.ValidationException;
import albaguard.service.ViolationService;

import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

/**
 * ViolationService 구현. 급여 계산 결과와 저장된 입력 데이터를 모아 사업장 규모에 맞는 위반 규칙을
 * 모두 검사하고, 위반 의심 항목을 한 목록으로 돌려준다.
 */
public class DefaultViolationService implements ViolationService {

    private final PayrollService payrollService;
    private final RecordService recordService;

    public DefaultViolationService(PayrollService payrollService, RecordService recordService) {
        this.payrollService = payrollService;
        this.recordService = recordService;
    }

    @Override
    public List<Violation> detect(YearMonth month) {
        PayrollResult payroll = payrollService.calculate(month); // 근로 조건이 없으면 ValidationException
        Contract contract = recordService.getContract()
                .orElseThrow(() -> new ValidationException("근로 조건을 먼저 저장해 주세요."));

        ViolationContext ctx = new ViolationContext(
                contract,
                month,
                recordService.getRecords(month),
                recordService.getDeductions(month),
                recordService.getReceivedPay(month),
                payroll);

        List<Violation> violations = new ArrayList<>();
        for (ViolationRule rule : RuleSets.violationRules(contract.businessSize())) {
            violations.addAll(rule.check(ctx));
        }
        return violations;
    }
}
