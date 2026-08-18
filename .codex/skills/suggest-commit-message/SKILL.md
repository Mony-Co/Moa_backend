---
name: suggest-commit-message
description: Inspect Moa's backend Git changes since their latest commit, then recommend short, plain Korean commit messages that cover the actual work without technical jargon. Use when the user asks what to write for a Moa backend commit or wants an easy summary of uncommitted work.
---

# Moa 백엔드 커밋 메시지 추천

실제 Git 변경을 확인한 뒤, 쉬운 한국어로 정확한 커밋 메시지를 추천한다. 파일을 수정하거나 `git add`, `git commit`, `git reset`, `git push` 같은 변경 명령은 실행하지 않는다.

## 변경 확인

- 이 저장소의 최근 커밋 제목, 스테이징 상태, 미스테이징 상태, 새 파일을 따로 확인한다.
- 백엔드 코드를 상세히 분석해야 하면, 먼저 프로젝트의 `implement-ddd-backend-feature` 스킬과 필수 참조 문서를 읽고 따른다.

  ```text
  git log -n 10 --format="%h%x09%s"
  git status --short
  git diff --cached --stat
  git diff --stat
  git ls-files --others --exclude-standard
  ```

- 파일 이름만 보고 추측하지 말고, 관련 diff와 새 소스 파일을 읽어 변경 목적을 확인한다.
- Git이 소유권 오류를 표시하면 그 명령에만 `-c safe.directory=<repo>`를 사용한다. 전역 Git 설정은 바꾸지 않는다.
- `.env`, 키, 토큰처럼 민감할 수 있는 파일은 파일명만 언급하고 커밋 대상에서 빼도록 알린다. 캐시·IDE 설정·빌드 결과물도 의도적으로 관리되는 경우가 아니면 제외한다.
- 변경이 없으면 `새로 커밋할 변경이 없습니다.`라고만 답한다.

## 쉬우면서 빠짐없는 제목 작성

- 최근 Moa 커밋의 형식을 따른다. 현재처럼 접두사 없는 한국어 제목이 자연스러우면 그대로 사용한다.
- 제목은 구현 방법보다 결과를 말한다. `연결하기`, `보여주기`, `추가하기`, `고치기`, `개선하기`처럼 쉬운 말을 우선한다.
- `API`, `DTO`, `프로필`, `스테이징` 같은 기술 용어는 쉬운 말로 바꿀 수 있으면 제목에 쓰지 않는다.
- 단, 쉬운 말로 줄이면서 중요한 작업을 하나라도 빼지 않는다. 서로 연결된 결과는 한 제목에 함께 담고, 제목이 길어지거나 두 작업이 독립적이면 커밋을 나눈다.
- 보통 15~45자 안에서 작성하고, `수정`, `작업`, `변경`처럼 내용이 없는 제목은 단독으로 쓰지 않는다.

## 응답 방식

기본으로는 아래처럼 짧게 답한다.

```markdown
추천: `<추천 메시지>`
- 담긴 내용: <쉬운 말로 2~3가지>

주의: <필요할 때만 한 줄>
```

- 대안은 의미가 실제로 다른 경우에만 하나 더 제안한다.
- 파일 목록, Git 해시, 긴 본문, 테스트 명령, 기술 설명은 사용자가 요청하거나 주의가 필요할 때만 추가한다.
- 스테이징된 변경과 스테이징되지 않은 변경이 섞여 있어 실수할 수 있을 때만 쉬운 말로 알려 준다.
