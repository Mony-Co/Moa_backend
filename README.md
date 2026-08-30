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

### 로컬 개인 피드 API

`bootRun`은 별도 프로필을 지정하지 않은 로컬 실행에서만 `local` 프로필을 활성화합니다. 로컬 실행 시 사용자·게시글·감정·태그 등의 임시 데이터는 자동으로 만들지 않습니다.

- 조회 API: `GET http://localhost:8080/api/v1/personal-feed?startDate=YYYY-MM-DD&endDate=YYYY-MM-DD`
- 추천 태그 API: `GET http://localhost:8080/api/v1/personal-feed/tags/recommendations` (현재 사용자가 개인 기록에 가장 많이 사용한 태그 상위 8개)
- 대표 감정 지정 API: `PUT http://localhost:8080/api/v1/personal-feed/posts/{postId}/representative-emotion`
- 대표 감정을 지정하면 해당 게시글의 기록 날짜에 대한 기존 대표 감정이 교체되며, 피드 응답의 각 게시글에는 `representative` 여부가 포함됩니다.
- 조회 기간에 개인 기록이 없으면 응답의 `data.emptyMessage`에 `해당 날짜에 작성된 감정 조각이 없어요`를 제공합니다.
- 이 API는 `local` 프로필에서만 인증 없이 열립니다. 운영 프로필에서는 노출되지 않으며, 카카오 로그인과 JWT 구현 뒤 현재 인증 사용자 기준 API로 교체합니다.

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
- 로컬 프로필의 개인 피드 조회 API

카카오 인가 코드 교환, JWT 발급·갱신, 파일 업로드와 각 도메인 CRUD는 이후 구현합니다.
