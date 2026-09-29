# Moa Backend

모아(Moa) Spring Boot API 서버입니다.

## 기술

- Java 21 / Spring Boot 4.1
- Gradle Groovy DSL
- Spring Security / OAuth2 Client
- Spring Data JPA / PostgreSQL / Flyway
- springdoc-openapi
- Docker Compose (PostgreSQL)

## 로컬 실행

### macOS / Linux

Docker를 실행하고 프로젝트 루트의 `.env`에 로컬 DB 접속 정보를 준비한 뒤 실행합니다. 이미 `.env`가 있다면 `DB_URL`이 사용할 DB를 가리키는지 확인합니다.

```bash
docker compose --env-file .env up -d postgres
./gradlew bootRun
```

`./gradlew` 실행 시 `permission denied`가 발생하면 `chmod +x gradlew`로 실행 권한을 부여합니다. Java 21이 필요하며 `java -version`으로 확인할 수 있습니다.

### Windows (PowerShell)

```powershell
Copy-Item .env.example .env
docker compose --env-file .env up -d
.\gradlew.bat bootRun
```

Spring Boot는 현재 작업 디렉터리의 `.env`를 개발 설정으로 자동으로 읽습니다. 로컬 Docker PostgreSQL을 사용할 때는 `POSTGRES_*`와 `DB_*` 값이 동일한 데이터베이스 정보를 가리켜야 합니다. `.env`에는 실제 비밀번호나 키를 저장할 수 있으므로 Git에 추가하지 않습니다.

로컬 PC에 이미 설치된 PostgreSQL과 충돌하지 않도록 프로젝트 PostgreSQL은 호스트 포트 `5433`을 사용합니다. 컨테이너 내부 포트는 `5432`입니다.

Supabase를 사용하는 경우 `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`는 Supabase 접속 정보로 설정하며, 로컬 Docker의 `POSTGRES_*` 값과 일치시킬 필요가 없습니다. `tenant/user ... not found` 오류가 발생하면 Supabase 대시보드의 **Connect → Session pooler**에서 호스트와 사용자명을 다시 확인합니다. 자세한 내용은 [Supabase 연결 오류 안내](https://supabase.com/docs/guides/troubleshooting/tenant-or-user-not-found)를 참고합니다.

- 상태 확인: `GET http://localhost:8080/api/v1/system/health`
- Actuator: `GET http://localhost:8080/actuator/health`
- Swagger UI: `http://localhost:8080/swagger-ui.html`

### 카카오 로그인 API

앱은 카카오 SDK로 로그인한 뒤 받은 **카카오 액세스 토큰**을 `POST /api/v1/auth/kakao`의 JSON 본문에 `{"accessToken":"..."}` 형태로 보냅니다. 서버는 카카오의 [토큰 정보 조회와 사용자 정보 조회 API](https://developers.kakao.com/docs/ko/kakaologin/rest-api)를 호출해 토큰, 발급 앱 ID, 사용자 ID를 검증합니다. 카카오 개발자 콘솔의 숫자 **앱 ID**를 `KAKAO_APP_ID`로 설정해야 합니다. 이 값은 REST API 키와 다릅니다.

로그인 응답의 `data`에는 `accessToken`(Moa JWT), `tokenType`(`Bearer`), `expiresAt`(UTC ISO 8601), `newUser`, `user`(`id`, `nickname`, `profileImageUrl`, 이미지가 없으면 `null`)가 포함됩니다. 다른 보호 API에는 `Authorization: Bearer <Moa JWT>`를 보냅니다. `GET /api/v1/auth/me`로 현재 사용자를 조회할 수 있습니다. 첫 로그인에는 사용자 계정을 만들고, 이후 로그인에는 카카오 닉네임과 프로필 이미지를 갱신합니다.

Moa JWT는 발급 후 1시간 동안 유효합니다. 만료되면 앱에서 카카오 로그인 절차를 다시 수행해야 합니다. 운영 환경에는 `MOA_JWT_SECRET`을 **Base64로 인코딩한 32바이트 이상의 임의 키**로 설정해야 합니다. 예를 들어 `openssl rand -base64 32`로 새 키를 생성할 수 있습니다. `local`/`test` 프로필에서 이 값이 비어 있으면 실행마다 임시 키를 생성하므로 재시작 전 JWT는 무효화됩니다. 토큰과 키를 저장소나 로그에 남기지 마세요.

입력 오류는 400, 유효하지 않거나 다른 카카오 앱에서 발급된 토큰은 401, 카카오 서비스 오류는 502를 반환합니다. 인증이 필요한 API에 Moa JWT가 없거나 유효하지 않으면 401을 반환합니다. 오류 본문은 `code`, `message`, `fields`, `timestamp` 형식입니다.

기존 `local` 프로필의 개인 피드·그룹 API는 개발용 데모 사용자와 무인증 경로를 계속 사용합니다. 카카오 로그인 사용자를 대상으로 한 피드·그룹 API 연결은 별도 작업이 필요합니다.

### 로컬 개인 피드 API

`bootRun`은 별도 프로필을 지정하지 않은 로컬 실행에서만 `local` 프로필을 활성화합니다. 로컬 실행 시 사용자·게시글·감정·태그 등의 임시 데이터는 자동으로 만들지 않습니다.

- 조회 API: `GET http://localhost:8080/api/v1/personal-feed?startDate=YYYY-MM-DD&endDate=YYYY-MM-DD`
- 추천 태그 API: `GET http://localhost:8080/api/v1/personal-feed/tags/recommendations` (현재 사용자가 개인 기록에 가장 많이 사용한 태그 상위 8개)
- 대표 감정 지정 API: `PUT http://localhost:8080/api/v1/personal-feed/posts/{postId}/representative-emotion`
- 대표 감정을 지정하면 해당 게시글의 기록 날짜에 대한 기존 대표 감정이 교체되며, 피드 응답의 각 게시글에는 `representative` 여부가 포함됩니다.
- 조회 기간에 개인 기록이 없으면 응답의 `data.emptyMessage`에 `해당 날짜에 작성된 감정 조각이 없어요`를 제공합니다.
- 이 API는 `local` 프로필에서만 인증 없이 열립니다. 운영 프로필에서는 노출되지 않으며, 운영용 피드 API를 추가할 때 인증 사용자 기준으로 연결해야 합니다.

## 테스트

macOS / Linux:

```bash
./gradlew test
./gradlew check
```

Windows (PowerShell):

```powershell
.\gradlew.bat test
.\gradlew.bat check
```

API·서비스 테스트는 PostgreSQL 호환 모드의 인메모리 H2를 사용하고, 마이그레이션은 별도 Flyway 테스트로 검증합니다. 로그인용 운영 마이그레이션은 `src/main/resources/db/migration`에서 관리합니다.

격리된 테스트 DB 검증에는 `./gradlew test`를 사용하세요. `bootRun`은 실행 인자로 `test` 프로필을 지정해도 `src/test/resources`의 설정을 읽지 않고 `.env`의 DB 연결 값을 주입합니다.

## 현재 구현 범위

- API 공통 성공/오류 응답
- 기본 보안 정책과 공개 상태 확인 API
- 카카오 액세스 토큰 검증, 사용자 가입·로그인, Moa JWT 발급·검증
- OpenAPI/Swagger
- MVP 도메인의 초기 데이터베이스 스키마
- 그룹 최대 5명 정책
- 로컬 프로필의 개인 피드 조회 API

카카오 인가 코드 교환과 Moa JWT 갱신, 운영용 피드·그룹 API 연결, 나머지 도메인 CRUD는 이후 구현합니다.
