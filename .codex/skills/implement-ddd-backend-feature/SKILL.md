---
name: implement-ddd-backend-feature
description: Java와 Spring 기반 백엔드 기능을 실용적인 DDD 원칙으로 분석·설계·구현한다. 새 업무 기능, 도메인 규칙, 승인·제출·반려 등 상태 변경, 트랜잭션 처리, Repository·외부 API 연동, Aggregate·Entity·Value Object 추가 작업에 사용한다. 단순 CRUD·조회에는 과도한 DDD 패턴을 피하고 Query Service 또는 조회 DTO를 사용해야 할 때도 사용한다.
---

# DDD Backend Feature Implementation

## Work flow

1. **Inspect before designing.** Read the requirement, existing bounded-context/package conventions, entities, schema/migrations, tests, and related APIs. Do not invent a business rule to fill a gap.
2. **State the use case.** Identify actor, input, authorization, success result, business rules, state transition, persistence changes, external calls, failure cases, and transaction boundary. Stop for clarification if aggregate ownership, existing transition rules, data migration, duplicate-request behavior, or external-failure behavior cannot be determined safely.
3. **Choose the smallest suitable model.**
   - Use an Aggregate when it owns state, behavior, invariants, or an ordered transition within a consistency boundary.
   - Use a Value Object only for meaningful values that need validation or type safety.
   - Use a Domain Service only for a pure rule that belongs to no single entity.
   - Use a Domain Event only for a meaningful completed fact with genuinely separate follow-up work.
   - Use a query repository/service and DTO/projection for lists, paging, statistics, reports, joins, and screen-only reads. Do not reconstruct aggregates merely to read them.
4. **Implement by responsibility.** Keep HTTP and validation in the controller, use-case coordination and transaction demarcation in the application service, business behavior in the domain model, and persistence/external transport details in infrastructure. Follow the repository's established package structure; do not add a new architecture or port layer without a concrete need.
5. **Protect state changes.** Load the aggregate, invoke its behavior, then persist it. Never implement a business transition solely as a direct SQL update or public setters. Keep other aggregates referenced by ID unless strong consistency is demonstrably required.
6. **Handle integration deliberately.** Put external API URL, authentication, headers, response DTOs, retry/timeout, and technical errors behind a named integration service/client. Do not expose external response models to the domain, and avoid long external calls inside a database transaction.
7. **Test the rule, then verify the feature.** Write fast domain unit tests for success, rejected transitions, invalid values, and invariants. Add application/integration/API tests when the change's risk and repository conventions require them. Run the project's relevant checks and report unrun verification.

## Design constraints

- Keep domain objects as ordinary Java objects; do not depend on Spring MVC, HTTP DTOs, MyBatis mappers/records, SQL, or external API DTOs.
- Keep controllers thin: receive/validate request, get authenticated caller, invoke application service, map HTTP response.
- Let an application-service method express one use case. It loads aggregates through domain repository interfaces, invokes domain behavior, saves results, and owns the transaction boundary; it does not duplicate core domain decisions.
- Separate persistence records, domain aggregates, API responses, and query projections when their concerns differ. A simple case may omit converters or extra DTOs.
- Do not introduce aggregates, value objects, commands, events, interfaces, or common modules solely for pattern compliance.

## Reference

Read [references/ddd-backend-guide.md](references/ddd-backend-guide.md) before making architecture decisions, implementing a state change, adding persistence or external integration, or performing the final review. It contains the detailed layer rules, decision criteria, forbidden patterns, and completion checklist.
