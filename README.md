# Moa Backend

모아(Moa)의 Spring Boot API 서버입니다.

## 기술

- Java 21 / Spring Boot 4.1
- Gradle Groovy DSL
- Spring Security / OAuth2 Client
- Spring Data JPA / PostgreSQL / Flyway
- springdoc-openapi
- Docker Compose (PostgreSQL, MinIO)

## 로컬 실행

```powershell
Copy-Item .env.example .env
docker compose up -d
.\gradlew.bat bootRun
```

- 상태 확인: `GET http://localhost:8080/api/v1/system/health`
- Actuator: `GET http://localhost:8080/actuator/health`
- Swagger UI: `http://localhost:8080/swagger-ui.html`

## 테스트

```powershell
.\gradlew.bat test
.\gradlew.bat check
```

테스트는 PostgreSQL 호환 모드의 인메모리 H2와 Flyway 마이그레이션을
사용합니다. 운영 스키마는 `src/main/resources/db/migration`에서 관리합니다.

## 현재 구현 범위

- API 공통 성공/오류 응답
- 기본 보안 정책과 공개 상태 확인 API
- OpenAPI/Swagger
- MVP 도메인의 초기 데이터베이스 스키마
- 그룹 최대 5명 정책

카카오 토큰 교환, JWT 발급/갱신, 파일 업로드와 각 도메인 CRUD는 이 기반 위에
추가합니다.
