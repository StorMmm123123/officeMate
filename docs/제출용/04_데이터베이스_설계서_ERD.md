# OfficeMate 데이터베이스 설계서 (ERD)

> 기준일: 2026-12-18
>
> 실제 MariaDB 테이블과 JPA 엔티티를 기준으로 작성했습니다. 예시 데이터로 쉽게 풀어 쓴 설명은 [05_테이블_설명.md](05_테이블_설명.md)에 있습니다.

| DB | 저장하는 것 |
|---|---|
| MariaDB 11.4 (`boot_db`) | 업무 데이터 (엔티티 7개), 챗봇 대화 기록 |
| PostgreSQL 17 + PGvector | 챗봇이 검색하는 규정 문서 조각 |

## 1. ERD

```mermaid
erDiagram
    DEPARTMENT |o--o{ USERS : "소속"
    USERS |o--o| DEPARTMENT : "부서장"
    USERS ||--o{ LEAVE_REQUEST : "휴가 신청"
    USERS ||--o{ RESERVATION : "회의실 예약"

    USERS {
        bigint id PK
        varchar email UK "로그인 ID"
        varchar password "BCrypt 암호화"
        varchar name "이름"
        varchar phone "연락처"
        enum role "USER, ADMIN"
        decimal annual_leave "1년 연차 일수"
        bigint department_id FK "소속 부서"
    }

    DEPARTMENT {
        bigint id PK
        varchar name UK "부서 이름"
        varchar phone "대표 연락처"
        bigint manager_id FK,UK "부서장"
    }

    LEAVE_REQUEST {
        bigint id PK
        bigint user_id FK "신청자"
        enum leave_type "연차, 반차"
        date start_date "시작일"
        date end_date "종료일"
        decimal days "사용 일수"
        varchar reason "사유"
        enum status "처리 상태"
        datetime created_at "신청 시각"
        bigint version "동시 수정 방지"
    }

    RESERVATION {
        bigint id PK
        bigint user_id FK "예약자"
        enum meeting_room "A, B, C"
        date reservation_date "예약 날짜"
        time start_time "시작 시간"
        time end_time "종료 시간"
        int attendees "참석 인원"
        varchar reason "사유"
        enum status "예약 상태"
    }

    NOTICE {
        bigint id PK
        date notice_date "공지 날짜"
        varchar title "제목"
        varchar content "내용"
        boolean block_leave "휴가 신청 불가"
        boolean block_reservation "회의실 예약 불가"
    }

    REGULATION_DOCUMENT {
        bigint id PK
        varchar file_name "파일 이름"
        enum category "규정 분류"
        datetime uploaded_at "올린 시각"
    }

    CHAT_QUOTA {
        varchar employee_key PK "직원별 대화 키"
        bigint used_tokens "사용한 토큰"
        bigint reset_at "충전 시각"
        varchar request_times "최근 질문 시각"
        bigint lease_until "잠금 만료 시각"
        varchar lease_id "잠금 번호"
    }
```

`NOTICE`, `REGULATION_DOCUMENT`, `CHAT_QUOTA`는 다른 테이블과 외래 키로 연결되지 않습니다. 이유는 3장에 적었습니다.

## 2. 관계

| 관계 | 종류 | 외래 키 | 설명 |
|---|---|---|---|
| 부서 – 직원 (소속) | 1 : N | `users.department_id` | 부서 없는 직원이 있을 수 있음 (NULL 허용) |
| 부서 – 직원 (부서장) | 1 : 1 | `department.manager_id` | 부서장 없는 부서가 있을 수 있음 (NULL 허용, UNIQUE) |
| 직원 – 휴가 신청 | 1 : N | `leave_request.user_id` | 신청자 필수 |
| 직원 – 회의실 예약 | 1 : N | `reservation.user_id` | 예약자 필수 |

- 부서와 직원은 **소속**과 **부서장**으로 두 번 연결됩니다.
- 휴가와 부서는 직접 연결하지 않습니다. 승인할 부서장은 `leave_request → users → department → manager_id` 순서로 찾습니다.

## 3. 테이블 설명

**필수**가 O이면 `NOT NULL`입니다.

### 3.1 `users` 직원
직원 한 명이 한 줄이며, 로그인 계정이기도 합니다.

| 컬럼 | 타입 | 필수 | 키 | 설명 |
|---|---|---|---|---|
| `id` | BIGINT | O | PK | 자동 증가 |
| `email` | VARCHAR(100) | O | UK | 로그인 ID |
| `password` | VARCHAR(255) | O | | BCrypt로 암호화한 값 |
| `name` | VARCHAR(30) | O | | 이름 |
| `phone` | VARCHAR(20) | | | 연락처 |
| `role` | ENUM | O | | `USER`(직원), `ADMIN`(관리자) |
| `annual_leave` | DECIMAL(4,1) | O | | 1년에 받는 연차 일수. 기본 15.0 |
| `department_id` | BIGINT | | FK | 소속 부서. 회원가입 직후나 부서를 해제하면 NULL |

- 부서장 여부는 `role`이 아니라 `department.manager_id`로 판단합니다.
- 잔여 연차는 저장하지 않고 `annual_leave - 승인된 휴가 일수 합계`로 계산합니다.

### 3.2 `department` 부서

| 컬럼 | 타입 | 필수 | 키 | 설명 |
|---|---|---|---|---|
| `id` | BIGINT | O | PK | 자동 증가 |
| `name` | VARCHAR(50) | O | UK | 부서 이름 |
| `phone` | VARCHAR(20) | | | 부서 대표 연락처 |
| `manager_id` | BIGINT | | FK, UK | 부서장 (`users.id`). 없으면 NULL |

- 컬럼이 하나라 부서장은 부서당 1명이고, UNIQUE라서 한 사람이 두 부서의 부서장이 될 수 없습니다.

### 3.3 `leave_request` 휴가 신청

| 컬럼 | 타입 | 필수 | 키 | 설명 |
|---|---|---|---|---|
| `id` | BIGINT | O | PK | 자동 증가 |
| `user_id` | BIGINT | O | FK | 신청자 |
| `leave_type` | ENUM | O | | `ANNUAL`(연차), `HALF_DAY`(반차) |
| `start_date` | DATE | O | | 시작일 |
| `end_date` | DATE | O | | 종료일. 반차는 시작일과 같음 |
| `days` | DECIMAL(5,1) | O | | 사용 일수. 반차는 0.5 |
| `reason` | VARCHAR(500) | O | | 사유 |
| `status` | ENUM | O | | `PENDING`(대기), `APPROVED`(승인), `REJECTED`(반려), `CANCELLED`(취소) |
| `created_at` | DATETIME(6) | O | | 신청 시각 |
| `version` | BIGINT | | | 승인과 취소가 동시에 일어나는 것을 막는 낙관적 락(`@Version`) |

- **내역은 삭제하지 않고 `status`만 바꿉니다.** 반려되거나 취소한 휴가도 기록으로 남습니다.
- 승인·반려·취소는 대기 상태에서만 할 수 있습니다.
- 반려·취소된 휴가는 연차 계산과 기간 겹침 검사에서 빠지므로 같은 날짜에 다시 신청할 수 있습니다. 이때 새 줄이 생깁니다.
- 승인자는 저장하지 않습니다. 대기 중인 휴가는 **직원의 현재 부서장**이 처리하므로, 부서를 옮기면 새 부서장에게 넘어갑니다.

### 3.4 `reservation` 회의실 예약

| 컬럼 | 타입 | 필수 | 키 | 설명 |
|---|---|---|---|---|
| `id` | BIGINT | O | PK | 자동 증가 |
| `user_id` | BIGINT | O | FK | 예약자 |
| `meeting_room` | ENUM | O | INDEX | `A`(4명), `B`(8명), `C`(12명) |
| `reservation_date` | DATE | O | INDEX | 예약 날짜 |
| `start_time` | TIME | O | | 시작 시간 |
| `end_time` | TIME | O | | 종료 시간 |
| `attendees` | INT | O | | 참석 인원. 정원 검사에 사용 |
| `reason` | VARCHAR(200) | O | | 사유 |
| `status` | ENUM | O | | `RESERVED`(확정), `CANCELED`(취소) |

- 휴가처럼 내역을 삭제하지 않습니다. 취소하면 `status`가 `CANCELED`로 바뀌고 기록은 남습니다.
- 회의실은 3개로 고정되어 있어 테이블 대신 `MeetingRoom` enum으로 관리합니다.
- 시간이 겹치는 예약을 찾을 때 쓰도록 `(meeting_room, reservation_date)`에 인덱스 `idx_reservation_room_date`를 두었습니다.

### 3.5 `notice` 공지

| 컬럼 | 타입 | 필수 | 키 | 설명 |
|---|---|---|---|---|
| `id` | BIGINT | O | PK | 자동 증가 |
| `notice_date` | DATE | O | | 공지 날짜. 여러 날 행사는 날짜마다 등록 |
| `title` | VARCHAR(100) | O | | 제목 |
| `content` | VARCHAR(1000) | | | 내용 |
| `block_leave` | BIT(1) | O | | 참이면 그날 휴가 신청 불가 |
| `block_reservation` | BIT(1) | O | | 참이면 그날 회의실 예약 불가 |

- **연결이 없는 이유:** 전 직원에게 적용되므로 특정 직원이나 부서에 속하지 않습니다. 휴가와 예약은 **날짜로** 공지를 확인합니다.

### 3.6 `regulation_document` 규정 문서

| 컬럼 | 타입 | 필수 | 키 | 설명 |
|---|---|---|---|---|
| `id` | BIGINT | O | PK | 자동 증가 |
| `file_name` | VARCHAR(255) | O | | 올린 파일 이름 |
| `category` | ENUM | O | | `HR`(인사), `ORGANIZATION`(조직), `LEAVE`(휴가), `MEETING_ROOM`(회의실), `SECURITY_IT`(보안·IT), `WELFARE`(복리후생) |
| `uploaded_at` | DATETIME(6) | O | | 올린 시각 |

- 파일 목록만 저장합니다. 내용은 조각으로 나누어 PGvector의 `vector_store`에 저장합니다.
- **연결이 없는 이유:** 조각이 다른 DB에 있어 외래 키를 걸 수 없습니다. 조각의 `metadata.documentId`로 어느 문서인지 구분합니다.

### 3.7 `chat_quota` 챗봇 사용량
직원마다 한 줄로, AI 비용이 과하게 나오지 않도록 사용량을 기록합니다.

| 컬럼 | 타입 | 필수 | 키 | 설명 |
|---|---|---|---|---|
| `employee_key` | VARCHAR(64) | O | PK | 직원별 대화 키. 예: `user:8` |
| `used_tokens` | BIGINT | | | 이번 주기에 쓴 토큰 (24시간에 30,000까지) |
| `reset_at` | BIGINT | | | 다시 충전되는 시각 (밀리초) |
| `request_times` | VARCHAR(2048) | | | 최근 1분의 질문 시각들 (1분에 10번까지) |
| `lease_until` | BIGINT | | | 답변을 만드는 동안의 잠금이 풀리는 시각 (밀리초) |
| `lease_id` | VARCHAR(255) | | | 잠금을 건 요청의 번호 |

- **연결이 없는 이유:** 직원 번호 대신 챗봇 대화 기록과 같은 문자열 키를 사용합니다.

## 4. 라이브러리가 만드는 테이블

엔티티로 만들지 않고 Spring AI가 만들어 사용합니다.

### 4.1 `SPRING_AI_CHAT_MEMORY` 챗봇 대화 기록 (MariaDB)

| 컬럼 | 타입 | 설명 |
|---|---|---|
| `conversation_id` | VARCHAR(36) | 대화 키. 예: `user:8` |
| `content` | TEXT | 메시지 내용 |
| `type` | VARCHAR(10) | 질문, 답변 등 메시지 종류 |
| `timestamp` | TIMESTAMP | 저장 시각 |
| `sequence_id` | BIGINT | 대화 안의 순서 |

### 4.2 `vector_store` 규정 조각 (PGvector)

| 컬럼 | 타입 | 설명 |
|---|---|---|
| `id` | UUID | PK |
| `content` | TEXT | 규정 조각의 원문 |
| `metadata` | JSON | `documentId`, `fileName`, `category` 등 |
| `embedding` | VECTOR(1536) | 조각의 뜻을 숫자로 바꾼 값. HNSW 인덱스로 검색 |

## 5. 핵심 규칙을 지키는 방법

| 규칙 | DB | Service |
|---|---|---|
| 이메일, 부서 이름 중복 금지 | UNIQUE | 저장 전에 검사 |
| 부서장은 부서당 1명, 한 사람은 한 부서만 | `manager_id` 컬럼 1개 + UNIQUE | |
| 부서장은 그 부서 소속이어야 함 | | 지정할 때 검사 |
| 직원이 있는 부서는 삭제 금지 | 외래 키 | 삭제 전에 검사 |
| 부서장은 부서 해제 금지 | | 부서장 해제를 먼저 하도록 안내 |
| 휴가 기간 겹침, 잔여 연차 초과 금지 | | 신청할 때 검사. 연차는 승인할 때 다시 검사 |
| 같은 회의실의 시간 겹침 금지 | 인덱스로 조회 | 예약·변경할 때 검사 |
| 불가일에 휴가 신청, 회의실 예약 금지 | | `notice`를 날짜로 검사 |
