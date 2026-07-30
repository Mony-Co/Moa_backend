# Moa Backend

모아(Moa) Spring Boot API 서버입니다.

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
docker compose --env-file .env up -d
.\gradlew.bat bootRun
```

Spring Boot는 현재 작업 디렉터리의 `.env`를 개발 설정으로 자동으로 읽습니다. `POSTGRES_*`와 `DB_*` 값은 반드시 동일한 데이터베이스 정보를 가리켜야 합니다. `.env`에는 실제 비밀번호나 키를 저장할 수 있으므로 Git에 추가하지 않습니다.

로컬 PC에 이미 설치된 PostgreSQL과 충돌하지 않도록 프로젝트 PostgreSQL은 호스트 포트 `5433`을 사용합니다. 컨테이너 내부 포트는 `5432`입니다.

- 상태 확인: `GET http://localhost:8080/api/v1/system/health`
- Actuator: `GET http://localhost:8080/actuator/health`
- Swagger UI: `http://localhost:8080/swagger-ui.html`

## 테스트

```powershell
.\gradlew.bat test
.\gradlew.bat check
```

테스트는 PostgreSQL 호환 모드의 인메모리 H2와 Flyway 마이그레이션을 사용합니다. 운영 스키마는 `src/main/resources/db/migration`에서 관리합니다.

## 현재 구현 범위

- API 공통 성공/오류 응답
- 기본 보안 정책과 공개 상태 확인 API
- OpenAPI/Swagger
- MVP 도메인의 초기 데이터베이스 스키마
- 그룹 최대 5명 정책

카카오 인가 코드 교환, JWT 발급·갱신, 파일 업로드와 각 도메인 CRUD는 이후 구현합니다.
