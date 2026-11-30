package albaguard.engine.rule;

import albaguard.domain.Contract;

import java.time.LocalDate;
import java.time.YearMonth;

/** 계약 기간(시작일~종료일)과 달의 관계 판단. 계약이 효력 없는 달은 위반 검사에서 건너뛴다. */
final class ContractPeriod {

    private ContractPeriod() {
    }

    /** 그 달 중 하루라도 계약 기간에 속하면 true. 종료일이 없으면 시작일 이후 모든 달. */
    static boolean overlaps(Contract contract, YearMonth month) {
        if (contract.startDate().isAfter(month.atEndOfMonth())) {
            return false;
        }
        return contract.endDate() == null || !contract.endDate().isBefore(month.atDay(1));
    }

    /** 그 달의 계약 상태를 판단하는 기준 날짜: 그 달 마지막 날, 계약 종료일이 더 빠르면 종료일. */
    static LocalDate judgeDate(Contract contract, YearMonth month) {
        LocalDate monthEnd = month.atEndOfMonth();
        return contract.endDate() != null && contract.endDate().isBefore(monthEnd) ? contract.endDate() : monthEnd;
    }
}
