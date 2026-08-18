---
name: design-jpa-query-api
description: "Spring Data JPA 기반 조회 API를 설계·리팩터링한다. 긴 Derived Query를 줄이고 조회 복잡도에 맞는 JPQL, Projection, Query Repository를 선택할 때 사용한다."
---

# JPA 조회 API 설계

읽기 API의 의도를 코드에서 먼저 드러낸다. 리포지터리 메서드명은 화면·유스케이스의 의미를 표현하고, 세부 필터·정렬·soft delete 조건을 모두 나열하지 않는다.

쓰기, 상태 전이, aggregate 규칙 변경에는 이 스킬 대신 `$implement-ddd-backend-feature`를 사용한다.

## 설계 순서

1. 호출 주체, 반환 화면, 필터, 정렬, 페이징, 필요한 연관 데이터와 예상 데이터량을 확인한다.
2. API 응답용 조회라면 entity를 HTTP 응답으로 직접 노출하지 않고 result DTO·record 또는 projection으로 변환한다.
3. 아래 기준으로 조회 방식을 고른다. 현재 프로젝트에 없는 Querydsl 같은 기술은 해당 요구가 생기기 전까지 추가하지 않는다.
4. controller는 입력 검증과 application/query service 호출만 담당한다. 서비스는 `@Transactional(readOnly = true)`로 조회와 DTO 변환을 담당한다.

## 조회 방식 선택

| 상황 | 권장 방식 |
| --- | --- |
| ID 또는 필드 1~2개로 찾는 단순 기술 조회 | 짧은 Derived Query (`findByKakaoId`) |
| 개인 피드처럼 의도가 분명하지만 필터·정렬 조건이 여러 개인 조회 | 의미 있는 이름의 `@Query` 메서드 (`findPersonalFeed`) |
| 조인, 선택 조건, 페이징, 집계, 통계, 화면 전용 컬럼이 복잡한 조회 | 전용 `XxxQueryRepository` + DTO projection |

Derived Query의 길이가 유스케이스를 설명하는 이름보다 길어지면 `@Query`로 옮긴다. 예를 들어 `findByAuthorKakaoIdAndPostTypeAndDeletedAtIsNullAndRecordDateBetweenOrderBy...` 대신 `findPersonalFeed`를 사용한다.

```java
@EntityGraph(attributePaths = {"author", "emotion", "tags"})
@Query("""
    select distinct p
      from PostEntity p
     where p.author.kakaoId = :kakaoId
       and p.postType = PERSONAL
       and p.deletedAt is null
       and p.recordDate between :startDate and :endDate
     order by p.recordDate desc, p.createdAt desc, p.id desc
    """)
List<PostEntity> findPersonalFeed(
        String kakaoId,
        LocalDate startDate,
        LocalDate endDate
);
```

## 성능과 일관성

- 결과 변환 중 지연 로딩으로 N+1이 생기지 않게, 필요한 to-one 관계에는 `@EntityGraph` 또는 fetch join을 사용한다.
- 컬렉션을 fetch join/EntityGraph로 가져오면 중복 행을 고려해 `distinct`를 검토한다. 컬렉션 fetch와 페이지네이션을 한 쿼리에 섞지 말고, ID 페이지 조회 후 상세를 가져오거나 DTO projection을 사용한다.
- 정렬은 항상 명시하고, 같은 정렬값에는 ID 등 안정적인 보조 정렬을 추가한다.
- 날짜 범위, 최대 범위, 권한과 soft delete 포함 여부는 서비스의 유스케이스 경계에서 확인한다.
- DB 고유 기능이 반드시 필요한 경우가 아니면 native SQL보다 JPQL을 우선한다.

## 완료 점검

- 메서드명이 조건 나열이 아닌 조회 목적을 표현하는가?
- 반환값이 API 전용 DTO·record 또는 명확한 변환 결과인가?
- 연관 데이터 조회가 N+1을 만들지 않는가?
- 페이징, 정렬, 빈 결과, 잘못된 필터 범위를 고려했는가?
