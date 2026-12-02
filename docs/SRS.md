# 알바 지킴이 작업 명세서

아르바이트 급여 검증 프로그램 (AlbaGuard)

| 항목 | 내용 |
|---|---|
| 팀원 | 노헌영 (백엔드, NoHeonYOung), 이소연 (프론트엔드, ssoyeonn1026) |
| 저장소 | https://github.com/ssoyeonn1026/javaproject |
| 버전 | 1차 제출 (2026-11-30) |
| 관련 문서 | CALC_RULES.md (계산 규칙 상세), 알바지킴이_설계도.html (설계도) |

---

## 1. 개요

### 1.1 배경과 목적
아르바이트를 하면 주휴수당, 야간수당, 휴업수당처럼 법으로 정해진 수당이 있지만 근로자가 직접 계산하기는 어렵다. 그래서 덜 받아도 모르고 넘어가는 경우가 많고, 지각 벌금이나 유니폼비처럼 원래 빼면 안 되는 돈이 빠지기도 한다.

알바 지킴이는 근로자가 입력한 근로 조건과 근무 기록으로 법정 급여를 계산하고, 실제로 받은 금액과 비교해 덜 받은 금액과 법 위반이 의심되는 항목을 보여 주는 데스크톱 프로그램이다. 이 문서는 프로그램이 할 일과, 프론트엔드와 백엔드가 주고받기로 한 데이터와 인터페이스를 정리한다.

### 1.2 범위
- 근로 조건, 근무 기록, 공제, 받은 금액 입력과 저장
- 법정 급여 계산 (기본급과 수당 6종)
- 받은 금액과 법정 급여 비교
- 위반 의심 항목 감지 (8종)
- 기간별 리포트(HTML) 저장

시급제 아르바이트 한 곳의 근로계약 하나만 다룬다. 연차휴가, 퇴직금, 세금·4대보험 금액 계산, 공휴일 자동 판단은 다루지 않는다. 사용자는 아르바이트 근로자 한 명이고, 인터넷 없이 동작하며 데이터는 사용자 컴퓨터의 JSON 파일에 저장한다. 계산 결과는 참고용이며 법률 자문을 대신하지 않는다.

### 1.3 용어
| 용어 | 뜻 |
|---|---|
| 근로 조건 | 근로계약으로 정한 시급, 근무 요일, 출퇴근 시각, 휴게시간, 계약 기간, 수습 여부, 사업장 규모 |
| 근무 기록 | 실제로 일한 하루의 기록 |
| 소정근로일 | 계약한 근무 요일이면서 계약 기간 안에 있는 날 |
| 법정 급여 | 법에 따라 받아야 하는 금액. 기본급과 수당의 합 |
| 세전 지급액 | 실제 입금액에 합법적으로 공제된 세금·보험 금액을 더한 값 |
| 기타 공제 | 지각 벌금, 유니폼비처럼 세금·보험 외에 임금에서 빠진 금액 |
| 5인 이상, 5인 미만 | 상시 근로자 수로 나눈 사업장 규모. 5인 미만에는 가산수당과 휴업수당 규정이 적용되지 않는다 |

---

## 2. 전체 구조와 역할 분담

### 2.1 계층 구조
화면(ui)은 service 패키지의 인터페이스만 호출하고, 백엔드는 그 인터페이스를 구현한다. 프론트엔드와 백엔드는 서로의 클래스를 직접 참조하지 않고, 가운데의 service와 domain만 함께 쓴다.

```mermaid
flowchart LR
  subgraph FE["프론트엔드"]
    UI["ui<br/>JavaFX 화면"]
    RP["report<br/>HtmlReportService"]
  end
  subgraph IF["공동 합의"]
    S["service<br/>인터페이스 5개"]
    D["domain<br/>record, enum"]
  end
  subgraph BE["백엔드"]
    E["engine<br/>계산, 비교, 위반 감지"]
    J["storage<br/>JSON 저장"]
  end
  F["service.fake<br/>가짜 구현"]
  UI -- 호출 --> S
  RP -- 호출 --> S
  E -. 구현 .-> S
  J -. 구현 .-> S
  F -. 구현 .-> S
  S --- D
```

| 패키지 | 담당 | 내용 |
|---|---|---|
| domain | 공동 | 주고받는 데이터 (record 9개, enum 4개) |
| service | 공동 | 서비스 인터페이스 5개, ValidationException |
| storage | 백엔드 | 데이터 저장 (JsonRecordService) |
| engine | 백엔드 | 급여 계산, 받은 금액 비교, 위반 감지와 그 규칙들 |
| service.fake | 프론트엔드 | 백엔드 완성 전 화면 개발에 쓰는 가짜 구현 |
| ui, report | 프론트엔드 | JavaFX 화면, HTML 리포트 |

### 2.2 역할 분담과 협업 방식
| 담당 | 맡은 일 |
|---|---|
| 노헌영 (백엔드) | domain과 service 초안, JSON 저장, 급여 계산, 받은 금액 비교, 위반 감지, 계산 규칙 조사, 단위 테스트 |
| 이소연 (프론트엔드) | 화면 설계와 구현, 가짜 구현, HTML 리포트, 화면과 백엔드 연결, 사용 설명서 |
| 공동 | domain과 service 변경 합의, 작업 명세서, 발표, 통합 테스트 |

브랜치는 main(최종), develop(통합), backend, frontend를 쓰고, 각자 브랜치에서 작업한 뒤 Pull Request로 develop에 합친다. domain과 service는 둘이 같이 쓰는 약속이라 합의한 뒤에만 바꾼다.

개발은 service 인터페이스를 먼저 정해 develop에 합치는 것으로 시작했다. 그 뒤 프론트엔드는 가짜 구현으로 화면을, 백엔드는 실제 구현을 동시에 만들었고, 둘 다 끝나면 App.java에서 가짜 구현을 실제 구현으로 바꾼다.

개발 환경은 Java 21, Gradle, JavaFX 21(AtlantaFX), Jackson(JSON), JUnit 5이다.

---

## 3. 기능 요구사항

### 3.1 유스케이스 다이어그램
![유스케이스 다이어그램](images/usecase.svg)

입력 유스케이스(UC-01부터 UC-04)는 저장 전에 입력값을 검증하고, 잘못된 입력이면 이유를 알림창으로 보여 준다. 조회 유스케이스(UC-05부터 UC-08)는 모두 법정 급여 계산을 포함한다.

### 3.2 유스케이스 목록
| ID | 유스케이스 | 설명 | 화면 | 메서드 |
|---|---|---|---|---|
| UC-01 | 근로 조건 설정 | 시급, 근무 요일, 출퇴근 시각, 계약 기간 등을 저장. 처음 실행하면 이 화면부터 안내 | 근로 조건 설정 | getContract, saveContract |
| UC-02 | 근무 기록 관리 | 날짜별 출퇴근, 휴게, 휴일 여부, 조기 퇴근 사유를 기록하고 수정, 삭제. 근로 조건이 먼저 있어야 함 | 근무 기록 | getRecords, addRecord, updateRecord, deleteRecord |
| UC-03 | 공제 기록 입력 | 지각 벌금, 유니폼비 등 빠진 금액 기록 | 근무 기록 | getDeductions, addDeduction, deleteDeduction |
| UC-04 | 받은 금액 입력 | 입금액, 세금·보험 공제액, 명세서 항목별 금액(선택) 입력 | 받은 금액 비교 | getReceivedPay, saveReceivedPay |
| UC-05 | 법정 급여 조회 | 그 달 법정 급여를 항목별 금액, 계산 설명, 합계로 표시 | 대시보드, 급여 상세 | calculate |
| UC-06 | 받은 금액 비교 | 법정 합계와 세전 지급액의 차액, 항목별 차액 표시. 받은 금액이 없으면 입력 안내 | 대시보드, 받은 금액 비교 | compare |
| UC-07 | 위반 의심 확인 | 위반 의심 항목을 종류, 날짜, 설명, 금액, 법 조항과 함께 표시 | 대시보드, 위반 알림 | detect |
| UC-08 | 기간 리포트 저장 | 기간 내 기록과 결과를 HTML 파일 하나로 저장 | 리포트 | export |

### 3.3 화면 목록 (프론트엔드 확인 필요)
| 화면 | 내용 |
|---|---|
| 대시보드 | 이번 달 요약(법정 급여, 받은 금액, 차액, 위반 수), 항목별 차트, 위반 미리보기 |
| 근로 조건 설정 | 근로 조건 입력 화면 |
| 근무 기록 | 월 달력, 날짜별 근무 목록, 기록 추가 창, 공제 기록 |
| 급여 상세 | 항목별 금액과 계산 설명 |
| 받은 금액 비교 | 받은 금액 입력과 항목별 비교 표 |
| 위반 알림 | 위반 의심 항목 목록 |
| 리포트 | 기간과 저장 폴더 선택 |

---

## 4. 계산 규칙 요약
계산식, 근거 법 조항, 예시는 CALC_RULES.md에 자세히 정리했다.

| 구분 | 항목 | 5인 미만 |
|---|---|---|
| 법정 급여 | 기본급, 주휴수당 | 적용 |
| 법정 급여 | 초과근로수당(단시간근로자), 연장근로수당, 휴일근로수당, 야간근로수당, 휴업수당 | 미적용 |
| 위반 감지 | 최저임금 미달, 수습 감액 위반, 주휴수당 미지급, 휴게시간 부족, 부당 공제, 근로계약서 미작성 | 적용 |
| 위반 감지 | 가산수당 미지급, 휴업수당 미지급 | 미적용 |

받은 금액은 다음과 같이 비교한다. 지각 벌금 같은 기타 공제는 세전 지급액에 더하지 않으므로 차액에 남는다.
```
세전 지급액 = 실제 입금액 + 세금·보험 공제액
차액 = 법정 급여 합계 - 세전 지급액   (양수면 덜 받음)
```

예를 들어 시급 10,320원, 월·수·금·토 18:00~23:00(휴게 30분), 5인 이상 사업장에서 2026년 11월에 계약일 17일을 모두 출근했다면 기본급 789,480원, 주휴수당 148,608원, 야간근로수당 87,720원으로 합계 1,025,808원이다. 이 값은 테스트로 확인한다.

---

## 5. 데이터 규격

### 5.1 공통 규칙
- 금액은 원 단위 int, 근무시간은 분 단위 int로 다룬다. 시간 단위로 바꿔 보여 주는 것은 화면에서 한다.
- 날짜와 시각은 LocalDate, LocalTime, YearMonth를 쓴다. 퇴근 시각이 출근 시각보다 이르면 다음 날 퇴근으로 본다.
- 데이터 클래스는 모두 record라서 만든 뒤 값을 바꿀 수 없다. 수정할 때는 새 객체를 만들어 update 메서드에 넘긴다.
- WorkRecord와 Deduction의 id는 화면에서 UUID로 만든다.

### 5.2 데이터 클래스
입력 데이터는 화면이 만들어 백엔드에 넘기는 데이터다.

```mermaid
classDiagram
  direction TB
  class Contract {
    <<record>>
    String workplaceName
    int hourlyWage
    LocalDate startDate
    LocalDate endDate
    Set~DayOfWeek~ workDays
    LocalTime scheduledStart
    LocalTime scheduledEnd
    int scheduledBreakMinutes
    boolean probation
    LocalDate probationEndDate
    BusinessSize businessSize
    boolean writtenContract
  }
  class WorkRecord {
    <<record>>
    String id
    LocalDate date
    LocalTime clockIn
    LocalTime clockOut
    int breakMinutes
    boolean holiday
    EarlyLeaveReason earlyLeaveReason
    String memo
  }
  class Deduction {
    <<record>>
    String id
    LocalDate date
    int amount
    String reason
  }
  class ReceivedPay {
    <<record>>
    YearMonth month
    int totalAmount
    int taxAndInsurance
    Map~PayItem,Integer~ breakdown
  }
```

결과 데이터는 백엔드가 계산해 화면에 돌려주는 데이터다.

```mermaid
classDiagram
  direction TB
  class PayrollResult {
    <<record>>
    YearMonth month
    int totalWorkMinutes
    List~PayLine~ lines
    int total
  }
  class PayLine {
    <<record>>
    PayItem item
    int amount
    String description
  }
  class ComparisonResult {
    <<record>>
    YearMonth month
    int legalTotal
    int receivedTotal
    int grossReceived
    int deductionTotal
    int difference
    List~ItemDifference~ items
  }
  class ItemDifference {
    <<record>>
    PayItem item
    int legalAmount
    Integer receivedAmount
    int difference
  }
  class Violation {
    <<record>>
    ViolationType type
    LocalDate date
    int amount
    String message
    String legalBasis
  }
  PayrollResult "1" *-- "0..*" PayLine
  ComparisonResult "1" *-- "0..*" ItemDifference
```

| enum | 값 |
|---|---|
| BusinessSize | 5인 미만, 5인 이상 |
| EarlyLeaveReason | 없음, 본인 사정, 고용주 지시 |
| PayItem | 기본급, 주휴수당, 초과근로수당, 연장근로수당, 야간근로수당, 휴일근로수당, 휴업수당 |
| ViolationType | 위반 종류 8가지 (4장 참고) |

enum마다 화면에 보여 줄 한글 이름을 돌려주는 label() 메서드가 있다.

### 5.3 필드에서 주의할 점
| 필드 | 의미 |
|---|---|
| Contract.endDate | 기간이 정해지지 않은 계약이면 null |
| Contract.workDays | 1개 이상이어야 한다. 주휴수당과 휴업수당 판단의 기준 |
| WorkRecord.holiday | 휴일 근무 여부. 공휴일은 프로그램이 판단하지 않고 사용자가 체크한다 |
| WorkRecord.earlyLeaveReason | 고용주 지시로 일찍 끝났으면 휴업수당 계산 대상 |
| ReceivedPay.taxAndInsurance | 합법적으로 빠진 세금·보험 금액. 덜 받은 돈에서 제외하기 위해 따로 받는다 |
| ReceivedPay.breakdown | 명세서 항목별 금액. 명세서가 없으면 빈 Map |
| ItemDifference.receivedAmount | 명세서에 그 항목이 없으면 null. 0원(지급 안 함)과 구분하기 위해 Integer를 쓴다 |
| ComparisonResult.difference | 법정 합계 - 세전 지급액. 양수면 덜 받은 것 |
| Violation.date | 한 달 전체에 해당하는 위반이면 null |

입력값이 잘못되면(시급 0원 이하, 출근과 퇴근 시각이 같음, 휴게가 근무시간보다 김, 공제 금액 0원 이하 등) 저장할 때 백엔드가 ValidationException을 던진다.

---

## 6. 인터페이스 규약
프론트엔드와 백엔드가 합의한 핵심 부분이다. 화면은 아래 인터페이스 타입으로만 서비스를 사용하고, 실제 구현 클래스 이름은 App.java에서만 쓴다.

### 6.1 서비스 인터페이스
| 인터페이스 | 메서드 | 반환 | 설명 | 구현 |
|---|---|---|---|---|
| RecordService | getContract() | Optional&lt;Contract&gt; | 저장된 근로 조건. 없으면 빈 Optional | JsonRecordService |
| | saveContract(Contract) | void | 근로 조건 저장 (덮어씀) | |
| | getRecords(YearMonth) | List&lt;WorkRecord&gt; | 그 달 근무 기록 (날짜순) | |
| | addRecord / updateRecord(WorkRecord) | void | 근무 기록 추가, 수정 | |
| | deleteRecord(String id) | void | 근무 기록 삭제 | |
| | getDeductions(YearMonth) | List&lt;Deduction&gt; | 그 달 공제 기록 | |
| | addDeduction(Deduction), deleteDeduction(String id) | void | 공제 추가, 삭제 | |
| | getReceivedPay(YearMonth) | Optional&lt;ReceivedPay&gt; | 그 달 받은 금액. 없으면 빈 Optional | |
| | saveReceivedPay(ReceivedPay) | void | 받은 금액 저장 (같은 달은 덮어씀) | |
| PayrollService | calculate(YearMonth) | PayrollResult | 그 달 법정 급여를 항목별로 계산 | DefaultPayrollService |
| ComparisonService | compare(YearMonth) | Optional&lt;ComparisonResult&gt; | 법정 급여와 받은 금액 비교. 받은 금액이 없으면 빈 Optional | DefaultComparisonService |
| ViolationService | detect(YearMonth) | List&lt;Violation&gt; | 위반 의심 항목 목록. 없으면 빈 목록 | DefaultViolationService |
| ReportService | export(YearMonth from, YearMonth to, Path dir) | Path | 기간 리포트를 HTML로 저장하고 파일 경로 반환 | HtmlReportService (프론트엔드) |

### 6.2 공통 약속
| 상황 | 처리 |
|---|---|
| 조회할 대상이 아직 없음 | 빈 Optional을 돌려준다 (근로 조건 저장 전, 받은 금액 입력 전) |
| 목록이 비어 있음 | null이 아니라 빈 List를 돌려준다 |
| 입력이 잘못됐거나 순서가 맞지 않음 | ValidationException을 던진다. 메시지는 화면에 그대로 띄울 수 있는 문장이다 (예: "근로 조건을 먼저 저장해 주세요.") |
| 저장 파일을 읽거나 쓸 수 없음 | UncheckedIOException. 화면 처리 방법은 연결 단계에서 정한다 |

### 6.3 데이터 전달 방식
1. 입력: 화면은 사용자가 입력한 값으로 record를 만들어 RecordService에 넘긴다. 백엔드는 검증한 뒤 JSON 파일에 저장한다.
2. 조회: 화면은 대상 월(YearMonth)만 넘긴다. 계산에 필요한 근로 조건과 근무 기록은 백엔드가 RecordService에서 직접 꺼낸다.
3. 결과: 백엔드는 PayrollResult, ComparisonResult, List&lt;Violation&gt;을 돌려주고, 화면은 이를 표와 차트로 보여 주기만 한다. 화면에서 따로 계산하지 않는다.
4. 연결: 객체 생성과 연결은 App.java 한 곳에서 한다.

```java
RecordService records = new JsonRecordService(Path.of("data/albaguard.json"));
PayrollService payroll = new DefaultPayrollService(records);
ComparisonService comparison = new DefaultComparisonService(payroll, records);
ViolationService violation = new DefaultViolationService(payroll, records);
// 화면에는 인터페이스 타입 변수만 넘긴다
```

---

## 7. 클래스 다이어그램

### 7.1 서비스 계층
구현 클래스가 다른 서비스를 쓸 때도 인터페이스 타입으로 받는다.

```mermaid
classDiagram
  direction TB
  class RecordService {
    <<interface>>
  }
  class PayrollService {
    <<interface>>
    +calculate(YearMonth) PayrollResult
  }
  class ComparisonService {
    <<interface>>
    +compare(YearMonth) Optional~ComparisonResult~
  }
  class ViolationService {
    <<interface>>
    +detect(YearMonth) List~Violation~
  }
  class ReportService {
    <<interface>>
    +export(YearMonth, YearMonth, Path) Path
  }
  class JsonRecordService {
    -Path file
  }
  class DefaultPayrollService {
    -RecordService recordService
  }
  class DefaultComparisonService {
    -PayrollService payrollService
    -RecordService recordService
  }
  class DefaultViolationService {
    -PayrollService payrollService
    -RecordService recordService
  }
  RecordService <|.. JsonRecordService
  PayrollService <|.. DefaultPayrollService
  ComparisonService <|.. DefaultComparisonService
  ViolationService <|.. DefaultViolationService
  ReportService <|.. HtmlReportService
  DefaultPayrollService --> RecordService
  DefaultComparisonService --> PayrollService
  DefaultComparisonService --> RecordService
  DefaultViolationService --> PayrollService
  DefaultViolationService --> RecordService
```

### 7.2 백엔드 내부: 규칙 구조
급여 항목 하나, 위반 종류 하나를 각각 규칙 클래스 하나로 만들었다. RuleSets가 사업장 규모에 맞는 규칙 목록을 고르고, 서비스는 그 목록을 차례로 실행해 결과를 모은다.

```mermaid
classDiagram
  direction LR
  class PayRule {
    <<interface>>
    +apply(PayContext) List~PayLine~
  }
  class ViolationRule {
    <<interface>>
    +check(ViolationContext) List~Violation~
  }
  class RuleSets {
    +payRules(BusinessSize)$ List~PayRule~
    +violationRules(BusinessSize)$ List~ViolationRule~
  }
  DefaultPayrollService --> RuleSets
  DefaultViolationService --> RuleSets
  DefaultPayrollService ..> PayRule
  DefaultViolationService ..> ViolationRule
  PayRule <|.. 수당규칙7개
  ViolationRule <|.. 위반규칙8개
```

| 구분 | 규칙 클래스 |
|---|---|
| 수당 규칙 (PayRule) | BasePayRule, WeeklyHolidayPayRule, PartTimeOvertimeRule, OvertimePayRule, HolidayPayRule, NightPayRule, ShutdownAllowanceRule |
| 위반 규칙 (ViolationRule) | MinimumWageRule, ProbationRule, WeeklyHolidayUnpaidRule, PremiumUnpaidRule, BreakTimeRule, ShutdownAllowanceUnpaidRule, UnfairDeductionRule, WrittenContractRule |

규칙에 필요한 데이터는 PayContext(근로 조건, 월, 근무 기록, 전월 마지막 주 기록)와 ViolationContext(근로 조건, 월, 근무 기록, 공제, 받은 금액, 급여 계산 결과)로 묶어 넘긴다. 여러 규칙이 같이 쓰는 계산(근무 시간, 소정근로일, 계약 기간 등)은 도우미 클래스로 따로 뺐다.

---

## 8. 동작 흐름

### 8.1 근무 기록 추가
```mermaid
sequenceDiagram
  actor U as 사용자
  participant V as 근무 기록 화면
  participant R as RecordService
  U->>V: 출퇴근 입력 후 저장
  V->>R: addRecord(WorkRecord)
  alt 입력 오류
    R-->>V: ValidationException(메시지)
    V-->>U: 알림창에 메시지 표시
  else 정상
    R->>R: JSON 파일에 저장
    V->>R: getRecords(month)
    R-->>V: List<WorkRecord>
    V-->>U: 달력, 목록 갱신
  end
```

### 8.2 대시보드 표시
```mermaid
sequenceDiagram
  actor U as 사용자
  participant V as 대시보드
  participant P as PayrollService
  participant C as ComparisonService
  participant X as ViolationService
  U->>V: 대시보드 열기 또는 월 변경
  V->>P: calculate(month)
  P-->>V: PayrollResult
  V->>C: compare(month)
  C-->>V: Optional<ComparisonResult>
  V->>X: detect(month)
  X-->>V: List<Violation>
  V-->>U: 요약, 차트, 위반 목록
```

비교와 위반 감지 서비스는 내부에서 PayrollService를 다시 호출해 법정 급여를 가져온다.

---

## 9. 설계 근거

### 9.1 프론트엔드와 백엔드 사이에 인터페이스를 둔 이유
화면은 보여 주는 일만, 백엔드는 계산과 저장만 한다. 둘 사이에 인터페이스를 두면 한쪽을 고쳐도 다른 쪽은 영향을 받지 않는다. 또 인터페이스를 먼저 합의해 두었기 때문에 프론트엔드는 가짜 구현으로 화면을 먼저 만들고, 백엔드는 실제 계산을 따로 만들 수 있었다. 화면은 인터페이스 타입만 알기 때문에 가짜 구현을 실제 구현으로 바꿀 때 App.java만 고치면 된다.

### 9.2 조회 메서드가 대상 월만 받는 이유
화면이 근로 조건과 근무 기록을 모아서 넘기게 하면, 화면이 계산에 무엇이 필요한지 알아야 한다. 월만 받고 필요한 데이터는 백엔드가 직접 가져오게 하면 화면은 계산 방법을 몰라도 된다. 주휴수당처럼 전월 기록까지 필요한 계산이 생겨도 화면 코드는 바뀌지 않는다.

### 9.3 구현 클래스끼리도 인터페이스로 연결한 이유
DefaultPayrollService는 JsonRecordService가 아니라 RecordService를 생성자로 받는다. 그래서 계산 코드는 데이터가 어디에 저장되는지 모르고, 테스트에서는 임시 저장소를 넣어 확인할 수 있다. 비교와 위반 감지 서비스는 급여를 직접 계산하지 않고 PayrollService를 호출하므로, 계산 로직이 한 곳에만 있어 화면마다 금액이 다르게 나오지 않는다.

### 9.4 계산 규칙을 클래스로 나눈 이유
수당과 위반 판단을 규칙 클래스로 나누고 같은 인터페이스를 구현하게 했다. 서비스는 규칙 목록을 반복해서 실행할 뿐이라, 규칙을 추가할 때 서비스 코드를 고치지 않고 클래스를 만들어 RuleSets에 등록하면 된다. 실제로 위반 규칙을 1개에서 8개로 늘리는 동안 DefaultViolationService는 바뀌지 않았다. 사업장 규모에 따라 적용할 규칙도 RuleSets 한 곳에서만 정한다.

### 9.5 데이터를 record로 만든 이유
domain 데이터는 화면과 백엔드 사이를 오가는 값이라 중간에 바뀌면 안 된다. record는 만든 뒤 값을 바꿀 수 없고, 생성자와 접근자, equals를 자동으로 만들어 준다. 입력값 검증은 record가 아니라 저장을 맡은 JsonRecordService에서 한다.

### 9.6 Optional과 예외를 나눈 기준
근로 조건이나 받은 금액을 아직 입력하지 않은 것은 오류가 아니므로 빈 Optional을 돌려준다. 근로 조건 없이 계산을 요청하거나 잘못된 값을 저장하려는 경우는 더 진행할 수 없으므로 ValidationException을 던진다. 이 예외는 RuntimeException을 상속해 필요한 곳에서만 잡도록 했고, 메시지는 화면에 그대로 띄울 수 있는 문장으로 쓴다.

### 9.7 금액을 정수로 계산한 이유
double은 소수를 정확히 나타내지 못해 원 단위 반올림에서 1원씩 차이가 날 수 있다. 금액은 원 단위 int, 시간은 분 단위 int로 두고 정수 연산으로 계산한 뒤 마지막에 반올림한다.

---

## 10. 비기능 요구사항
- 정확성: CALC_RULES.md의 계산식을 따르고, 규칙마다 경계값을 포함한 단위 테스트로 확인한다.
- 신뢰성: 저장할 때 임시 파일에 먼저 쓴 뒤 교체해, 저장 중에 프로그램이 꺼져도 기존 데이터가 손상되지 않는다.
- 사용성: 잘못된 입력은 이유를 문장으로 알려 주고, 위반 의심 항목에는 관련 금액과 법 조항을 함께 보여 준다.
- 유지보수성: 수당이나 위반 규칙은 클래스를 추가하고 RuleSets에 등록해 늘린다.
- 개인정보: 데이터는 사용자 컴퓨터에만 저장하고 외부로 보내지 않는다.

---

## 11. 진행 현황 (2026-11-30)
| 구분 | 내용 | 상태 |
|---|---|---|
| 백엔드 | 데이터 클래스와 서비스 인터페이스 | 완료 |
| 백엔드 | JSON 저장, 급여 계산(수당 7종), 받은 금액 비교, 위반 감지(8종) | 완료, 단위 테스트 151개 통과 |
| 프론트엔드 | (담당자 작성 예정) | |
| 공동 | 화면과 백엔드 연결, 통합 테스트 | 12월 첫째 주 |
| 공동 | 사용 설명서, 발표 준비 | 12월 둘째 주 |
