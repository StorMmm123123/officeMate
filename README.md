# OfficeMate

사내 업무 도우미입니다. 휴가·비품 신청과 승인을 처리하고, AI 챗봇이 사내 규정(RAG)과 내 신청 내역(Tool)을 함께 보고 답합니다.

## 기술 스택
- **Backend:** Spring Boot 4.0.x, Java 17, Spring Data JPA, Spring Security 7 + JWT
- **AI:** Spring AI 2.0.x (Chat · RAG · Tool) – Backend 프로젝트 안의 `ai/` 패키지
- **DB:** MariaDB (업무 데이터) + PGvector (문서 임베딩)
- **Frontend:** React + TypeScript (Vite)

## 폴더 구조
```
backend/    Spring Boot + Spring AI
frontend/   React
docs/       산출물 문서
```

## 실행 방법
**프론트엔드** (Node 24)
```bash
cd frontend
npm install
npm run dev   # http://localhost:5173, /api 요청은 localhost:8080으로 전달
```
자세한 구조는 [`frontend/README.md`](frontend/README.md)를 봅니다.

## 팀원과 담당
| 이름 | 역할 | 담당 기능 |
|---|---|---|
| | | |

## 협업
- 처음 오셨다면 [`docs/00_GitHub_초기설정_가이드.md`](docs/00_GitHub_초기설정_가이드.md)의 **9단계부터** 따라 하세요.
- 커밋·PR 규칙은 [`CONTRIBUTING.md`](CONTRIBUTING.md)를 봅니다.
