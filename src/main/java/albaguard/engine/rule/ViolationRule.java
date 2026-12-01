package albaguard.engine.rule;

import albaguard.domain.Violation;

import java.util.List;

/**
 * 위반 유형 하나를 검사하는 규칙의 공통 인터페이스.
 * 새 규칙은 이 인터페이스를 구현한 뒤 RuleSets에 등록한다.
 */
public interface ViolationRule {

    /**
     * 검사 재료로 위반 의심 항목을 찾는다.
     *
     * @param ctx 근로 조건, 근무 기록, 공제, 받은 금액, 급여 계산 결과
     * @return 위반 의심 항목. 없으면 빈 목록. 판단에 필요한 입력이 없으면 건너뛰고 빈 목록
     */
    List<Violation> check(ViolationContext ctx);
}
