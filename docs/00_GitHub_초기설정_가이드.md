# OfficeMate 초기 설정 가이드

조직을 만든 뒤 팀원 전원이 같은 코드를 실행할 수 있을 때까지의 설정을 순서대로 정리한 문서입니다.
우리 팀은 **monorepo 하나 + fork 방식**으로 작업합니다.

**초기 설정 완료 기준:** 팀원 전원이 자기 fork를 clone해서 실행하고, 로그인 API 호출에 성공하는 것 (12/15 18:00 체크포인트)


| 구분      | 담당                         | 해당 단계           |
| ------- | -------------------------- | --------------- |
| 조직 설정   | 조직 owner (팀장)              | 1\~2단계          |
| repo 설정 | repo admin (팀장 또는 위임받은 1명) | 3\~7단계          |
| 팀 합의    | 전원                         | 8단계 (협업 규칙)     |
| 개인 준비   | 전원                         | 9\~10단계         |


> 설정 담당은 한 명으로 정합니다. 여러 명이 동시에 설정을 바꾸면 서로 덮어씁니다.

URL에 나오는 `OfficeMate-project`(조직)와 `officeMate`(repo)는 우리 팀 이름입니다.

---

## 1단계. 조직 만들기 (owner)

1. GitHub 오른쪽 위 **프로필 사진 → Your organizations**로 갑니다.
2. **New organization**을 누릅니다.
 바로가기: [https://github.com/account/organizations/new](https://github.com/account/organizations/new)
3. **Free** 플랜을 고르고, 조직 이름과 연락 이메일을 입력합니다.
4. "This organization belongs to"는 **My personal account**를 고릅니다.

## 2단계. 조직 설정 (owner)

조직 설정 화면은 **조직 페이지([https://github.com/OfficeMate-project](https://github.com/OfficeMate-project)) → 상단 탭 맨 오른쪽 ⚙ Settings**에 있습니다.

> 프로필 사진 → Settings는 **개인 계정 설정**이라서 조직 설정이 없습니다.
> 조직 Settings 탭은 owner에게만 보입니다.

### 2-1. 팀원 초대

- 경로: **조직 페이지 → People 탭 → Invite member**
- 바로가기: [https://github.com/orgs/OfficeMate-project/people](https://github.com/orgs/OfficeMate-project/people)
- 팀원의 GitHub 아이디를 검색해서 초대합니다. 역할은 **Member**로 둡니다.
- 팀원은 **이메일이나 GitHub 알림에서 초대를 수락**해야 합니다. 수락하기 전에는 목록에 "Pending"으로 보입니다.

### 2-2. 멤버 기본 권한

- 경로: **조직 Settings → 왼쪽 메뉴 Access → Member privileges**
- 바로가기: [https://github.com/organizations/OfficeMate-project/settings/member_privileges](https://github.com/organizations/OfficeMate-project/settings/member_privileges)


| 항목                  | 권장값       | 이유                                          |
| ------------------- | --------- | ------------------------------------------- |
| Base permissions    | **Write** | PR 승인이 머지 조건으로 인정되려면 리뷰어에게 Write 이상이 필요합니다. |
| Repository creation | 기본값 (허용)  |                                             |
| Repository forking  | 기본값       | repo가 Public이라 별도 설정 없이 fork할 수 있습니다.       |


> Write 권한이 있으면 원본 repo에 직접 push할 수도 있습니다. fork 방식을 지키려면 **5단계 main 보호 규칙이 꼭 필요합니다.**
> **조직 Owner는 Base permissions와 관계없이 모든 repo의 Admin입니다.** 멤버의 역할(Owner / Member)은 People 탭에서 확인합니다.

---

## 3단계. repo 만들기 (owner 또는 위임받은 사람)

1. **조직 페이지 → Repositories 탭 → New repository**로 갑니다.
2. Owner가 **OfficeMate-project**(조직)로 되어 있는지 확인합니다. 개인 계정으로 되어 있으면 안 됩니다.
3. Repository name에 `officeMate`를 입력합니다.
4. **Public**을 고릅니다.
   - Free 플랜에서 Private repo에는 브랜치 보호 규칙(5단계)을 걸 수 없습니다.
   - Public이니 `.env`와 API 키를 절대 커밋하지 않습니다.
5. **Add a README file에 체크합니다.**
   - 빈 repo는 **fork할 수 없습니다.** 첫 커밋이 하나는 있어야 팀원이 fork할 수 있습니다.
   - 실수로 빈 repo를 만들었다면 repo 페이지의 "creating a new file" 링크로 README 하나를 커밋하면 됩니다.

## 4단계. repo 기본 설정 (repo admin)

repo 설정 화면은 **repo 페이지 → 상단 탭 맨 오른쪽 ⚙ Settings**에 있습니다.

### 4-1. General

- 경로: **repo Settings → General** (왼쪽 메뉴 맨 위)
- 바로가기: [https://github.com/OfficeMate-project/officeMate/settings](https://github.com/OfficeMate-project/officeMate/settings)


| 섹션            | 항목                                            | 권장값                                                     |
| ------------- | --------------------------------------------- | ------------------------------------------------------- |
| (맨 위)         | Description                                   | `사내 업무 도우미 – Spring Boot + Spring AI + React`           |
| Features      | Issues                                        | 켜기                                                      |
| Features      | Wikis                                         | 끄기 (문서는 repo의 `docs/`에 둡니다)                             |
| Pull Requests | Allow merge commits                           | 끄기                                                      |
| Pull Requests | Allow squash merging                          | **켜기** (Default commit message: **Pull request title**) |
| Pull Requests | Allow rebase merging                          | 끄기                                                      |
| Pull Requests | Always suggest updating pull request branches | 켜기                                                      |
| Pull Requests | Automatically delete head branches            | 켜기                                                      |


> Squash merge만 쓰면 **PR 제목이 main의 커밋 메시지가 됩니다.** 그래서 8단계에서 PR 제목 형식을 정하고, 6단계 CI로 검사합니다.

### 4-2. 팀원 권한 확인

- 경로: **repo Settings → 왼쪽 메뉴 Access → Collaborators and teams**
- 바로가기: [https://github.com/OfficeMate-project/officeMate/settings/access](https://github.com/OfficeMate-project/officeMate/settings/access)


| 역할    | 누구             | 이유              |
| ----- | -------------- | --------------- |
| Admin | 팀장 (필요하면 1명 더) | 설정 변경과 보호 규칙 관리 |
| Write | 나머지 팀원         | PR 리뷰와 승인       |


> Admin은 보호 규칙을 끄거나 repo를 삭제할 수 있습니다. Admin을 전원에게 주지 않습니다.
> 목록의 인원이 팀원 수와 맞는지 확인합니다.

### 4-3. fork PR에서 CI 자동 실행

- 경로: **repo Settings → 왼쪽 메뉴 Code and automation → Actions → General**
- 바로가기: [https://github.com/OfficeMate-project/officeMate/settings/actions](https://github.com/OfficeMate-project/officeMate/settings/actions)
- **Approval for running fork pull request workflows from contributors** 항목을 확인합니다.
- fork에서 온 PR의 CI가 "Approve and run" 버튼을 누르기 전까지 멈춰 있으면, 이 설정 때문입니다. admin이 PR 화면에서 버튼을 눌러 주거나, 승인 범위를 낮춥니다.

## 5단계. main 브랜치 보호 규칙 (repo admin)

fork 방식이 지켜지게 하는 가장 중요한 설정입니다.

- 경로: **repo Settings → 왼쪽 메뉴 Code and automation → Rules → Rulesets → New ruleset → New branch ruleset**
- 바로가기: [https://github.com/OfficeMate-project/officeMate/settings/rules](https://github.com/OfficeMate-project/officeMate/settings/rules)


| 항목                                                                 | 설정값                                                          |
| ------------------------------------------------------------------ | ------------------------------------------------------------ |
| Ruleset Name                                                       | `main 보호`                                                    |
| Enforcement status                                                 | **Active**                                                   |
| Bypass list                                                        | 비워 둠 (팀장도 PR로 머지)                                            |
| Target branches                                                    | **Add target → Include default branch**                      |
| Restrict deletions                                                 | ✅                                                            |
| Block force pushes                                                 | ✅                                                            |
| Require a pull request before merging                              | ✅                                                            |
| └ Required approvals                                               | **1** (셀프 승인은 GitHub이 자동으로 막음)                               |
| └ Dismiss stale pull request approvals when new commits are pushed | ✅                                                            |
| └ Require conversation resolution before merging                   | ✅                                                            |
| └ Allowed merge methods                                            | **Squash**                                                   |
| Require status checks to pass                                      | ✅ `pr-title` (6단계 CI가 한 번 돌고 나면 목록에 나타남). |


맨 아래 **Create**를 누릅니다.

**확인 방법:** 팀원 한 명이 원본 repo의 main에 직접 push해 봅니다. 거부되면 정상입니다.

## 6단계. 첫 커밋에 넣을 파일 (repo admin)

### 6-1. 폴더 구조

```
officeMate/
├── backend/
│   └── src/main/
│       ├── java/.../officemate/
│       │   ├── config/  controller/  entity/  exception/
│       │   ├── repository/  service/  runner/
│       │   ├── security/          ← JWT, 필터, @CurrentUser
│       │   └── ai/                ← Chat, RAG, Tool (같은 프로젝트 안)
│       └── resources/
│           ├── application.properties   ← 값은 ${환경변수}로만
│           ├── prompts/                 ← 시스템 프롬프트 .st
│           └── rag-docs/                ← 규정 문서 (RAG 적재용)
├── frontend/
│   └── src/  api/  components/  hooks/  pages/  store/
├── docs/                 ← 산출물 문서 7종, ERD
│   └── ai-eval/          ← RAG Before/After, Tool 선택 로그
├── .github/
│   ├── workflows/pr-title.yml
│   ├── pull_request_template.md
│   ├── ISSUE_TEMPLATE/feature.md, bug.md
│   └── CODEOWNERS
├── docker-compose.yml    ← MariaDB + PGvector
├── .env.example
├── .gitignore
├── CONTRIBUTING.md       ← 8단계 협업 규칙
└── README.md
```

### 6-2. 파일별 용도


| 파일                                 | 용도                                                        |
| ---------------------------------- | --------------------------------------------------------- |
| `README.md`                        | 프로젝트 소개, 실행 방법, 팀원별 담당                                    |
| `CONTRIBUTING.md`                  | 8단계 협업 규칙                                                 |
| `.gitignore`                       | `.env`, `target/`, `build/`, `dist/`, `.next/`, `node_modules/`, `.idea/` 제외 |
| `.env.example`                     | 필요한 환경변수 이름만 적음 (비밀 값은 비움)                                |
| `docker-compose.yml`               | MariaDB(3306)와 PGvector(5432)를 한 번에 실행                    |
| `.github/workflows/pr-title.yml`   | PR 제목 형식 검사 (8-2 규칙)                                      |
| `.github/pull_request_template.md` | PR 양식: 담당자, 변경 내용, 테스트 방법, 관련 이슈                          |
| `.github/ISSUE_TEMPLATE/`          | 이슈 양식 (기능, 버그)                                            |
| `.github/CODEOWNERS`               | PR이 열리면 리뷰어를 자동 지정                                        |


> PR 템플릿, CODEOWNERS, `pr-title` 검사는 **fork에서 온 PR에도 그대로 적용됩니다.**

### 6-3. PR 제목 검사 workflow

`.github/workflows/pr-title.yml`

```yaml
name: PR Title

on:
  pull_request:
    types: [opened, edited, reopened, synchronize]

permissions: {}

jobs:
  pr-title:
    name: pr-title
    runs-on: ubuntu-latest
    steps:
      - name: PR 제목이 커밋 규칙을 따르는지 검사
        env:
          TITLE: ${{ github.event.pull_request.title }}
        run: |
          # 범위 (be) 등은 생략 가능 (강사님 가이드 예시: "feat: 문서 업로드 API")
          pattern='^(feat|fix|refactor|docs|test|chore|style)(\((be|fe|ai|docs|infra)\))?: .+'
          if printf '%s' "$TITLE" | grep -Eq "$pattern"; then
            echo "✅ PR 제목 형식이 올바릅니다: $TITLE"
          else
            echo "❌ PR 제목 형식이 올바르지 않습니다: $TITLE"
            echo "   '타입(범위): 내용' 또는 '타입: 내용' 형식으로 작성해 주세요. (콜론 뒤 한 칸 띄우기)"
            echo "   타입: feat, fix, refactor, docs, test, chore, style"
            echo "   범위(선택): be, fe, ai, docs, infra"
            echo "   예) feat(be): 휴가 신청 API 구현"
            exit 1
          fi
```

> 이 검사는 secret을 쓰지 않아서 fork PR에서도 그대로 동작합니다.

---

## 7단계. 이슈 라벨과 담당 (repo admin, 선택)

- 경로: **repo 페이지 → Issues 탭 → Labels**
- `be`, `fe`, `ai`, `docs` 라벨을 추가하면 이슈를 범위별로 거를 수 있습니다.
- 4일 프로젝트라 Projects 보드는 없어도 됩니다. 이슈와 담당자(Assignees)만으로 충분합니다.

---

## 8단계. 협업 규칙 (전원 합의 → `CONTRIBUTING.md`)

### 8-1. 브랜치


| 브랜치                  | 위치         | 용도            | 직접 push  |
| -------------------- | ---------- | ------------- | -------- |
| `main`               | 원본 repo    | 통합 브랜치, 제출 기준 | ❌ (PR로만) |
| `feature/*`, `fix/*` | **내 fork** | 기능 개발, 버그 수정  | ⭕        |


- 브랜치 이름: `feature/<이슈번호>-<기능-이름>` 예) `feature/12-leave-request`, `fix/20-jwt-expire`
- 사람별이 아니라 **기능별**로 브랜치를 만듭니다.
- 하루 안에 머지할 수 있는 크기로 작업을 나눕니다.

### 8-2. 커밋과 PR 제목

```
타입(범위): 내용      ← 권장
타입: 내용            ← 범위 생략도 허용 (강사님 가이드 예시 형식)
```

콜론(`:`)은 괄호에 **붙여 쓰고**, 뒤에 한 칸 띄웁니다.
강사님은 **커밋 이력으로 개인 기여도를 확인**합니다. "수정", "ㅇㅇ" 같은 메시지 대신 무엇을 했는지 쓰세요.


| 타입         | 용도                                  |
| ---------- | ----------------------------------- |
| `feat`     | 새 기능, 새 API, 새 화면, UI 추가·변경         |
| `fix`      | 버그 수정 (UI 깨짐 포함)                    |
| `refactor` | 기능 변경 없는 코드 개선                      |
| `docs`     | 문서                                  |
| `test`     | 테스트 코드                              |
| `chore`    | 빌드, 설정, 의존성 추가                      |
| `style`    | 코드 포맷팅만 (CSS·디자인 변경은 `feat`나 `fix`) |



| 범위      | 대상                                               |
| ------- | ------------------------------------------------ |
| `be`    | `backend/` 업무 기능 (엔티티, API, Security)            |
| `ai`    | `backend/.../ai/` (Chat, RAG, Tool, 프롬프트, 규정 문서) |
| `fe`    | `frontend/`                                      |
| `docs`  | `docs/` 산출물 문서                                   |
| `infra` | `docker-compose.yml`, `.github/`, 루트 설정 파일       |


예시

- `feat(be): 휴가 신청 API 구현`
- `feat(ai): 규정 문서 RAG 적재와 부서 메타데이터 필터`
- `fix(be): 다른 사용자 휴가 조회 시 403 반환`
- `feat(fe): 로그인 화면과 토큰 저장`
- `docs(docs): API 설계서 휴가 API 추가`
- `chore(infra): PGvector docker-compose 추가`

> Squash merge라서 **PR 제목이 main의 커밋 메시지가 됩니다.** PR 안의 작은 커밋 메시지는 자유롭게 써도 되지만, 같은 형식을 권장합니다.
> PR 제목이 틀리면 `pr-title` 검사가 실패합니다. 이때는 PR 제목만 고치면 됩니다.

### 8-3. PR 규칙

- PR 템플릿의 담당자, 변경 내용, 테스트 방법(Postman 결과나 스크린샷), 관련 이슈(`close #번호`)를 채웁니다.
- `pr-title` 검사 통과와 리뷰어 1명 이상의 승인이 있어야 머지할 수 있습니다.
- **머지(병합)는 팀장님이 합니다.** 강사님 가이드에서 Team Lead 역할이 "Git 관리(PR 병합)"입니다. 승인이 끝나면 팀장님께 알립니다.
- 셀프 승인은 할 수 없습니다. 승인 뒤에 새 커밋을 올리면 다시 승인받아야 합니다.
- 리뷰 코멘트는 모두 해결(Resolve)해야 머지할 수 있습니다.
- 리뷰 요청에는 **반나절 안에** 응답합니다. 4일 프로젝트라 하루를 기다리면 일정이 밀립니다.
- PR을 만들 때 **Allow edits by maintainers**를 켜 둡니다.

### 8-4. 충돌 줄이기

- 내 기능의 코드는 내 도메인 파일 안에서 작업합니다. 예: `LeaveRequest*`, `LeaveTools`
- 아래 **공통 파일**은 담당자만 고치고, 다른 사람은 수정이 필요하면 먼저 팀에 공유합니다.
  - `backend/pom.xml`, `application.properties`, `SecurityConfig`, `DataSourceConfig`, `ErrorCode`
  - `frontend/package.json`, 라우터 설정, 공통 레이아웃
  - `docker-compose.yml`, `.env.example`
- 매일 아침 `upstream/main`을 내 브랜치에 반영합니다. (10-3 참고)

### 8-5. 환경변수와 보안

- 이 저장소는 **공개(Public)**입니다.
- `.env`는 커밋하지 않습니다. 새 변수는 `.env.example`에 이름만 추가합니다.
- `VITE_`로 시작하는 FE 환경변수는 브라우저에 그대로 노출됩니다. 비밀 키를 넣지 않습니다.
- **OpenAI API 키 공유:** 누구 키를 쓸지 정하고, 단체 채팅방이 아니라 **개인 DM**으로만 전달합니다.
- 키를 실수로 GitHub에 올렸다면 **즉시 강사님께 알려 키를 폐기·재발급**합니다. 커밋을 지우는 것만으로는 부족합니다. (강사님 가이드 2.5절)
- 키는 환경변수(`OPENAI_API_KEY`)로만 씁니다. 코드, 커밋, 로그, 캡처 화면, 발표 자료에 노출하지 않습니다.

### 8-6. AI 코딩 도구 사용 규칙 (강사님 가이드 7절)

- AI 도구는 써도 됩니다. 단, **자기 커밋의 코드는 직접 설명할 수 있어야 합니다.** 발표 질의응답과 개별 평가(이해도 30점)에서 확인합니다.
- **API 키, `.env` 내용, 비밀번호를 AI 도구에 붙여 넣지 않습니다.**
- AI가 만든 코드는 버전을 확인합니다. 기준은 **Spring Boot 4, Spring Security 7, Spring AI 2.0, jjwt 0.12**입니다. AI는 `WebSecurityConfigurerAdapter`나 jjwt 0.11 문법 같은 구버전 코드를 자주 만듭니다.
- 오류가 나면 오류 메시지 전체와 관련 코드를 함께 보여 주고, 수정 이유를 이해한 뒤 반영합니다.

### 8-7. 매일 스탠드업

- 매일 15분: 어제 한 일 / 오늘 할 일 / 막힌 점
- 막힌 점은 혼자 반나절 이상 붙잡지 말고 바로 공유합니다.

---

## 9단계. 로컬 개발 환경 (전원)


| 도구             | 버전  | 확인 명령                                        |
| -------------- | --- | -------------------------------------------- |
| JDK            | 17  | `java -version`                              |
| IntelliJ IDEA  | 최신  | `backend/` 폴더를 프로젝트로 엽니다                     |
| Docker Desktop | 최신  | `docker --version`, `docker compose version` |
| Node.js        | LTS | `node -v` (FE 담당만 필수)                        |
| Git            | 최신  | `git --version`                              |


1. `.env.example`을 복사해서 `.env`를 만들고 값을 채웁니다.
   ```bash
    cp .env.example .env
   ```
2. DB를 실행합니다.
   ```bash
    docker compose up -d
    docker compose ps     # mariadb, pgvector 둘 다 running이면 정상
   ```
3. IntelliJ에서 `backend/`를 열고 애플리케이션을 실행합니다.
   - 환경변수는 Run Configuration → Environment variables에 넣거나, `.env`를 읽는 플러그인을 씁니다.
4. Postman으로 회원가입 → 로그인을 호출해 JWT가 나오면 성공입니다.

## 10단계. fork와 작업 흐름 (전원)

### 10-1. fork하고 clone하기

1. 원본 repo 페이지([https://github.com/OfficeMate-project/officeMate](https://github.com/OfficeMate-project/officeMate)) 오른쪽 위 **Fork**를 누릅니다.
2. Owner를 **내 개인 계정**으로 두고 **Create fork**를 누릅니다.
3. 터미널에서 아래를 실행합니다.

```bash
git clone https://github.com/<내아이디>/officeMate.git
cd officeMate
git remote add upstream https://github.com/OfficeMate-project/officeMate.git
git remote -v    # origin = 내 fork, upstream = 원본 이 보이면 성공
```

### 10-2. 기능 하나를 작업하는 흐름

```bash
git fetch upstream
git checkout -b feature/12-leave-request upstream/main   # 항상 최신 원본에서 시작

# ...작업, 커밋...
git commit -m "feat(be): 휴가 신청 API 구현"

git push origin feature/12-leave-request                 # 내 fork에 push
```

그다음 GitHub의 내 fork 페이지에서 **Compare & pull request**를 누르고, 아래처럼 맞춥니다.

- **base repository:** `OfficeMate-project/officeMate`, base: `main`
- **head repository:** `<내아이디>/officeMate`, compare: `feature/12-leave-request`
- **PR 제목**은 8-2 형식으로 씁니다.
- **Allow edits by maintainers**를 켭니다.

### 10-3. 최신 main을 내 브랜치에 반영하기

```bash
git fetch upstream
git rebase upstream/main          # 충돌이 나면 해결한 뒤 git rebase --continue
git push -f origin feature/12-leave-request
```

### 규칙

- 강제 push(`-f`)는 **내 fork에만** 합니다.
- 내 fork의 `main`에는 직접 작업하지 않습니다. 항상 `upstream/main`에서 브랜치를 만듭니다.
- 커밋 전에 `git status`로 `.env`가 포함되지 않았는지 확인합니다.

---

## 최종 점검 체크리스트

**조직 (owner)**

- [ ] 팀원 전원이 초대를 수락함 (People 탭에 Pending이 없음)
- [ ] Base permissions가 Write로 설정됨

**repo (admin)**

- [ ] 첫 커밋이 있음 (fork할 수 있는 상태)
- [ ] Admin은 팀장만, 나머지는 Write
- [ ] Squash merge만 허용, 기본 커밋 메시지는 PR 제목, 머지 후 브랜치 자동 삭제
- [ ] main 보호 규칙이 Active이고, 직접 push가 거부되는 것을 확인함
- [ ] `pr-title` 검사가 status check로 걸려 있음
- [ ] PR 템플릿, 이슈 템플릿, CODEOWNERS, `.gitignore`, `.env.example`, `docker-compose.yml`, `CONTRIBUTING.md`가 올라감

**팀 합의 (전원)**

- [ ] 커밋·PR 제목 형식, 브랜치 이름 규칙에 동의함
- [ ] 공통 파일 담당자를 정함
- [ ] OpenAI API 키를 누구 것으로 쓸지, 어떻게 전달할지 정함

**팀원 (전원)**

- [ ] JDK 17, Docker, IntelliJ 설치 확인
- [ ] fork 완료, `git remote -v`에 origin과 upstream이 모두 보임
- [ ] `docker compose up -d`로 DB 2개가 running 상태
- [ ] 백엔드 실행 후 로그인 API로 JWT를 받음 ← **초기 설정 완료**
- [ ] 테스트 PR 1건을 올리고 `pr-title` 검사 통과, 승인, 머지까지 해 봄 (README에 자기 이름과 담당 추가 등)