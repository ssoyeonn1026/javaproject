package albaguard.engine.rule;

import albaguard.domain.Contract;

import java.time.LocalDate;
import java.util.Optional;

/**
 * 수습 기간 최저임금 90% 감액이 허용되는지 판단한다 (최저임금법 제5조 제2항, docs/CALC_RULES.md V2).
 * 아래를 모두 만족해야 허용: 수습 중, 계약 기간 1년 이상(기간 없는 계약 포함), 수습 시작(계약 시작일) 후 3개월 이내,
 * 수습 종료일 이전. 단순노무 업무 종사자는 감액할 수 없지만 업무 종류를 입력받지 않아 판단하지 않는다.
 */
final class ProbationReduction {

    private ProbationReduction() {
    }

    /** 해당 날짜에 최저임금의 90%까지 감액해 지급해도 되면 true. */
    static boolean isAllowedOn(Contract contract, LocalDate date) {
        return deniedReason(contract, date).isEmpty();
    }

    /** 감액이 허용되지 않는 이유(사용자에게 보여 줄 문장). 허용되면 빈 값. */
    static Optional<String> deniedReason(Contract contract, LocalDate date) {
        if (!contract.probation()) {
            return Optional.of("수습 중이 아니라서");
        }
        LocalDate start = contract.startDate();
        if (contract.endDate() != null && contract.endDate().isBefore(start.plusYears(1).minusDays(1))) {
            return Optional.of("계약 기간이 1년 미만이라서");
        }
        if (date.isAfter(start.plusMonths(3))) {
            return Optional.of("수습 시작 후 3개월이 지나서");
        }
        if (contract.probationEndDate() != null && date.isAfter(contract.probationEndDate())) {
            return Optional.of("수습 기간이 끝나서");
        }
        return Optional.empty();
    }
}
