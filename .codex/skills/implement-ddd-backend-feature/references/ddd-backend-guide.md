# 실용적 DDD 백엔드 구현 기준

## 1. 목표와 적용 범위

목표는 DDD 패턴의 양이 아니라 업무 개념과 규칙을 코드에서 명확히 표현하고, 변경 범위를 올바른 경계에 유지하는 것이다.

다음에는 이 기준을 충분히 적용한다.

- 새 업무 기능, 업무 규칙, 상태 변경
- 여러 테이블을 함께 바꾸는 업무 흐름
- 외부 API와 도메인 모델의 연동
- 기존 트랜잭션 로직의 구조 개선
- Aggregate, Entity, Value Object, Repository, 도메인 이벤트의 도입

다음에는 축소 적용한다.

- 코드성 데이터, 단순 목록·화면 조회, 통계·리포트
- 업무 규칙이나 상태 전이가 없는 단순 CRUD

조회 전용 기능은 Aggregate를 복원하지 말고 query repository/service와 조회 DTO·projection을 사용한다.

## 2. 계층과 의존성

기본 흐름은 `interfaces → application → domain`이며, infrastructure는 domain repository interface 또는 application이 필요로 하는 기술 구현을 제공한다. 기존 프로젝트의 패키지 규칙이 있으면 그것을 우선한다.

| 계층           | 책임                                                                            | 두지 말아야 할 것                                       |
| -------------- | ------------------------------------------------------------------------------- | ------------------------------------------------------- |
| Domain         | 업무 개념, 상태, 불변 조건, 행동, domain repository interface, domain exception | HTTP, Spring MVC, MyBatis, SQL, DB record, 외부 API DTO |
| Application    | 유스케이스, aggregate 조회/행동 호출/저장, 권한 흐름 조정, 트랜잭션             | 핵심 업무 판단의 중복, HTTP·SQL·외부 통신 상세          |
| Interfaces     | HTTP 입력 검증, 인증 사용자 추출, application 호출, HTTP 응답                   | mapper/repository 직접 호출, SQL, 핵심 상태 변경        |
| Infrastructure | repository 구현, mapper/SQL, 변환, 외부 client와 integration service            | 기술 객체를 domain에 노출                               |

Domain 객체는 특별한 근거 없이 `@Component`, `@Service`, `@Repository`, `@RestController`, `@Mapper`를 붙이지 않는 순수 Java 객체로 유지한다.

## 3. 구현 전 분석

다음을 작성하거나 코드·문서·테스트·스키마에서 확인한다.

```text
기능 목적 / 호출 주체 / 시작 조건 / 입력값 / 출력값
권한 조건 / 업무 규칙 / 상태 변화 / 실패 조건
DB 변경 / 외부 시스템 연동 / 중복 요청 처리 / 트랜잭션 경계
```

새 기능이 기존 bounded context에 자연스럽게 속하는지 먼저 판단한다. 다른 context의 내부 entity나 repository를 직접 참조하지 않는다. 연동에는 공개 application service, context 전용 DTO, integration service, event, 변환 계층 중 필요한 최소 방식을 선택한다.

유스케이스는 사용자의 목적을 드러내는 이름으로 정한다. 예: `SubmitRiskAssessment`, `ApproveWorkPermit`. `saveData`, `processData`, `handleRequest` 같은 이름을 피한다.

HTTP request와 application input/command는 기본적으로 하나로 충분하다. 로그인 사용자, path ID, 현재 시각, HTTP 문자열의 domain type 변환처럼 HTTP 형식과 유스케이스 의미가 크게 다를 때만 분리한다. API 입력 객체를 domain entity로 직접 역직렬화하지 않는다.

## 4. Aggregate와 domain model 판단

Aggregate는 트랜잭션에서 반드시 함께 지켜야 하는 일관성 경계다. 다음이 있으면 Aggregate를 검토한다.

- 상태와 행동, 여러 값 사이의 불변 조건
- 상태 전이 순서와 잘못된 변경의 차단
- 하나의 트랜잭션으로 유지해야 하는 일관성

Aggregate를 작게 유지하고, 다른 aggregate는 객체 전체가 아닌 ID로 참조한다. 모든 테이블이 aggregate는 아니다.

Entity는 식별자와 변경되는 생명주기를 갖고, 상태 변경을 업무 행동으로 제공한다. 다음처럼 처리한다.

```java
public void submit(UserId submitterId, LocalDateTime submittedAt) {
    if (!status.canSubmit()) {
        throw new InvalidAssessmentStatusException(status);
    }
    status = AssessmentStatus.SUBMITTED;
    this.submitterId = submitterId;
    this.submittedAt = submittedAt;
}
```

`setStatus`, `setSubmitterId`처럼 public ser로 상태 전이를 조합하지 않는다. 단, 단순 데이터성 entity에 억지로 행동 메서드를 늘리지 않는다.

Value Object는 `Money`, `Period`, `Email`, `CasNumber`, 의미 있는 ID처럼 값 자체로 의미가 정해지고 검증 또는 타입 안전성이 필요한 경우에만 만든다. 불변으로 두고 생성 시 검증하며 값 기반 동등성을 제공한다. 모든 문자열·숫자를 value object로 바꾸지 않는다.

Domain Service는 단일 entity에 자연스럽게 속하지 않는 순수 업무 계산·판단에만 사용한다. 외부 API 호출, 파일·메시지 연동, 단순 조회는 domain service가 아니다. entity가 할 수 있는 행동을 `assessmentDomainService.submit(assessment)`로 빼지 않는다.

Domain Event는 이미 발생한 의미 있는 사실이며, 다른 aggregate/context의 독립 후속 처리가 필요할 때만 사용한다. 예: `RiskAssessmentSubmitted`. 단순 호출을 숨기기 위해 event를 만들지 않는다.

## 5. Repository, 조회, persistence

Repository interface는 domain에 두고 aggregate 단위로 정의한다.

```java
public interface RiskAssessmentRepository {
    Optional<RiskAssessment> findById(AssessmentId id);
    void save(RiskAssessment assessment);
}
```

`updateStatus(id, status)`처럼 repository 또는 SQL이 핵심 전이 규칙을 대신 수행하게 하지 않는다. 핵심 변경은 aggregate를 조회해 domain method를 호출한 뒤 저장한다.

복잡한 조건, 조인, paging, 통계, report, 화면 전용 read model은 query repository/service에서 처리한다. Aggregate 전체 복원은 피한다.

MyBatis 등 persistence adapter에서는 domain repository를 구현하고 mapper와 필요한 converter를 사용한다. `Domain Aggregate`, `Persistence Record`, `API Response`, `Query Summary`는 용도가 다르면 분리한다. 단순한 경우에는 record/converter를 추가하지 않아도 되지만 DB 구조가 domain model을 지배하지 않게 한다.

## 6. Application service와 상태 변경

한 public method는 하나의 유스케이스를 표현한다. 기본적인 쓰기 흐름은 다음과 같다.

```java
@Transactional
public void submit(SubmitRiskAssessmentInput input) {
    RiskAssessment assessment = repository.findById(input.assessmentId())
        .orElseThrow(() -> new RiskAssessmentNotFoundException(input.assessmentId()));

    assessment.submit(input.submitterId(), clock.now());
    repository.save(assessment);
}
```

Application service는 aggregate를 조회하고 행동을 요청하고 저장하며 트랜잭션 경계를 명확히 한다. 기술 예외는 필요할 때 업무 예외로 변환하고, 시간에 의미가 있으면 `Clock`을 고려한다. 단순 전달이어도 유스케이스와 트랜잭션 경계를 드러낸다면 유지할 수 있다.

승인·제출·반려·취소를 다음처럼 단순 column update로만 구현하지 않는다.

```sql
UPDATE ASSESSMENT SET STATUS = 'APPROVED' WHERE ASSESSMENT_ID = ?
```

대신 `aggregate 조회 → 현재 상태·권한·불변 조건 확인 → domain 행동 호출 → 저장` 흐름을 사용한다. 전이 규칙은 aggregate 또는 status enum/policy에 둔다. 단순 상태값에 과도한 상태 패턴을 적용하지 않는다.

## 7. 외부 시스템과 트랜잭션

외부 API 통신은 명확히 이름 붙인 integration service/client에 분리한다. 이 계층이 URL, 인증, header, HTTP client, 외부 JSON DTO, timeout/retry, 통신 실패와 잘못된 응답을 처리하고 내부 객체로 변환한다. application service가 이 세부사항을 직접 알지 않게 한다.

장시간 외부 API 호출을 DB transaction 내부에서 수행하지 않는다. 한 transaction에서 여러 aggregate를 과도하게 변경하지 않는다. 다음을 검토한다.

- 한 유스케이스에서 변경되는 데이터 범위와 원자성
- 외부 호출 실패 때 일부 DB 변경이 남는지
- migration/기존 데이터 영향 여부
- concurrent/duplicate request 결과

동시성 제어, 인덱스, 실행 계획은 필요할 때 별도로 검토한다.

## 8. 테스트 기준

핵심 domain rule을 빠른 단위 테스트로 우선 검증한다. Spring context, DB, MyBatis, 외부 API, HTTP server 없이 실행 가능해야 한다.

최소한 다음을 테스트한다.

- 정상 업무 행동과 이후 상태
- 허용되지 않는 상태 전이
- value object의 잘못된 값
- 핵심 불변 조건과 domain exception
- domain service의 순수 업무 판단

변경 위험도와 프로젝트 관례에 따라 application/repository/API integration test도 추가한다. 특히 인증, 권한, 파일, 삭제, 동시성, migration 같은 중요 변경은 성공·실패·권한 없음·경계값과 실제 계층을 통과하는 통합 테스트를 포함한다.

## 9. 금지와 재검토 조건

다음을 피한다.

- controller의 mapper/repository 직접 호출 및 핵심 규칙 처리
- application service의 setter 기반 상태 변경·규칙 중복
- domain의 HTTP/외부 API/MyBatis 객체 의존
- 다른 aggregate 내부 entity 직접 수정
- repository/SQL에서 핵심 상태 전이 실행
- domain entity API 응답 직접 반환
- 모든 table을 aggregate, 모든 service를 domain service로 취급
- 필요 없는 port, command, event, abstraction, common module 추가

다음은 구현을 멈추고 근거를 확인하거나 질문해야 하는 신호다.

- aggregate 경계, 기존 상태 전이, DB 용어와 업무 용어의 의미가 불명확함
- 서로 다른 context의 table을 하나의 aggregate로 묶으려 함
- 여러 aggregate의 강한 일관성 변경이 필요함
- 삭제, migration, 운영 데이터 영향이 있음
- 외부 실패 또는 duplicate request 처리 기준이 없음
- 기존 코드와 요구사항이 충돌함

## 10. 완료 점검

- 핵심 규칙과 상태 전이가 domain에 있고 aggregate가 이를 통제하는가?
- domain이 HTTP, persistence, external DTO에 의존하지 않는가?
- application method가 하나의 use case 및 명확한 transaction을 표현하는가?
- controller가 얇고 API input/entity/response가 필요에 맞게 분리되었는가?
- persistence와 external integration이 infrastructure에 격리되었는가?
- 정상·실패·경계 상태와 불변 조건을 테스트했는가?
- 불필요한 계층, DTO, event, interface, value object를 추가하지 않았는가?
