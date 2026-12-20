# API 설계서

> 담당: 김민진 (4번) / 작성일: 2026-12-16
> 구현된 API를 모두 정리했습니다. Postman 컬렉션은 `docs/postman/`에 있습니다.
> 각 영역의 규칙은 [02_요구사항_정의서.md](02_요구사항_정의서.md), 엔티티 설명은 [04_데이터베이스_설계서_ERD.md](04_데이터베이스_설계서_ERD.md)에 있습니다.

## 1. 공통 규칙

| 항목 | 내용 |
|---|---|
| 기본 주소 | 로컬 `http://localhost:8080`, 모든 API는 `/api`로 시작 |
| 형식 | 요청·응답 모두 JSON (`Content-Type: application/json`) |
| 날짜·시간 | 날짜 `yyyy-MM-dd` (예: `2026-12-22`), 시간 `HH:mm` (예: `14:00`). 응답의 시간은 `14:00:00`으로 올 수 있음 |
| 로그인 사용자 | 회원가입·로그인을 뺀 모든 API는 `Authorization: Bearer <accessToken>` 헤더가 있어야 합니다. 토큰은 `POST /api/auth/login`으로 받습니다. 없으면 401 `UNAUTHORIZED`, 깨졌거나 만료되면 401 `INVALID_TOKEN`입니다. `/api/admin/**`는 `ADMIN` 토큰만 들어갑니다 (아니면 403 `FORBIDDEN`) |
| 권한 표기 | 공개 = 로그인 없이, 로그인 = 로그인 사용자, 관리자 = `ADMIN`만, 부서장 = 그 부서의 부서장만, 본인 = 그 데이터를 만든 사람만 |
| 실행 조건 | 규정 문서와 챗봇은 `backend/.env`에 PGvector 접속 정보(`PG_*`)가 있어야 하고, 챗봇은 `OPENAI_API_KEY`도 있어야 답합니다 |

### 상태 코드
| 코드 | 쓰는 경우 |
|---|---|
| 200 OK | 조회, 수정 성공 |
| 201 Created | 생성 성공. `Location` 헤더에 새 자원 주소 (휴가 신청은 `Location` 없음) |
| 204 No Content | 삭제·취소 성공 (본문 없음) |
| 400 Bad Request | 입력값 검증 실패, 규칙 위반 (예: 운영 시간 밖) |
| 401 Unauthorized | 로그인 안 함 (토큰 없음, 깨진 토큰, 만료된 토큰, 로그인 실패) |
| 403 Forbidden | 권한 없음 (관리자 전용, 부서장 전용, 남의 예약·휴가) |
| 404 Not Found | 대상이 없음 |
| 409 Conflict | 현재 상태와 충돌 (중복, 시간 겹침, 이미 취소됨, 동시 수정) |
| 429 Too Many Requests | 챗봇 사용 한도를 넘었거나 앞 답변을 만드는 중 |

### 에러 응답 형식 (모든 API 공통)
```json
{
  "status": 409,
  "code": "RESERVATION_TIME_CONFLICT",
  "message": "같은 시간에 이미 예약된 회의실입니다.",
  "errors": [],
  "timestamp": "2026-12-16T14:00:00"
}
```
- `code`는 에러 종류 이름입니다. 화면과 챗봇은 `message`를 그대로 보여 주면 됩니다.
- `errors`는 `@Valid` 검증 실패 때만 필드별로 채워집니다. 예: `{ "field": "reason", "rejectedValue": "", "reason": "예약 사유는 필수입니다." }`

### 공통 에러 코드
| 코드 | 상태 | 내용 |
|---|---|---|
| `INVALID_INPUT` | 400 | 입력값이 올바르지 않음 (`@Valid` 실패, 필수 쿼리 파라미터 누락. 예: `date` 없이 빈 회의실 검색) |
| `INVALID_TYPE` | 400 | 값의 형식이 틀림 (예: 날짜 자리에 문자) |
| `INVALID_REQUEST_BODY` | 400 | 요청 본문을 읽을 수 없음 (JSON 오류, 없는 enum 값) |
| `RESOURCE_NOT_FOUND` | 404 | 없는 주소 |
| `METHOD_NOT_ALLOWED` | 405 | 지원하지 않는 HTTP 메서드 |
| `CONCURRENT_MODIFICATION` | 409 | 다른 요청이 먼저 같은 데이터를 바꿈. 다시 시도 |
| `INTERNAL_SERVER_ERROR` | 500 | 서버 오류 |
| `UNAUTHORIZED` | 401 | 토큰 없이 로그인이 필요한 API를 부름 |
| `INVALID_TOKEN` | 401 | 토큰이 깨졌거나 만료됨. 다시 로그인 |
| `FORBIDDEN` | 403 | 권한이 없음 (예: 일반 직원이 관리자 API를 부름) |
| `USER_NOT_FOUND` | 404 | 직원을 찾을 수 없음 |

## 2. API 목록

| 영역 | 메서드 | 경로 | 설명 | 권한 |
|---|---|---|---|---|
| 1. 인증 | POST | `/api/auth/signup` | 회원가입 (권한 `USER`, 연차 15일, 부서 없음) | 공개 |
| | POST | `/api/auth/login` | 로그인 → `{ accessToken }` (JWT, 1시간) | 공개 |
| | GET | `/api/users/me` | 내 정보 (토큰의 직원) | 로그인 |
| 2. 부서 | POST | `/api/departments` | 부서 생성 | 관리자 |
| | GET | `/api/departments` | 부서 목록 (부서장 포함, 이름순) | 로그인 |
| | GET | `/api/departments/{id}` | 부서 상세 | 로그인 |
| | PUT | `/api/departments/{id}` | 부서 수정 (이름, 연락처) | 관리자 |
| | DELETE | `/api/departments/{id}` | 부서 삭제 (직원이 있으면 409) | 관리자 |
| | PUT | `/api/departments/{id}/manager` | 부서장 지정 (기존 부서장은 교체) | 관리자 |
| | DELETE | `/api/departments/{id}/manager` | 부서장 해제 | 관리자 |
| | GET | `/api/departments/{id}/users` | 부서별 직원 목록 | 로그인 |
| | POST | `/api/departments/{id}/users` | 부서 없는 직원 배정 (여러 명) | 관리자 |
| 2. 직원 | GET | `/api/employees?name=&departmentId=` | 직원 검색 (이름 부분 일치, 부서) | 로그인 |
| | GET | `/api/employees/unassigned` | 부서 없는 직원 목록 (이름순, 관리자 계정 제외) | 관리자 |
| | DELETE | `/api/employees/{id}/department` | 부서 해제 (부서장이면 409) | 관리자 |
| 2. 공지 | POST | `/api/notices` | 공지 등록 (휴가 불가·회의실 불가 표시) | 관리자 |
| | GET | `/api/notices?date=` | 공지 목록 (date가 있으면 그날 공지만) | 로그인 |
| | DELETE | `/api/notices/{id}` | 공지 삭제 | 관리자 |
| 3. 휴가 | POST | `/api/leaves` | 휴가 신청 (연차·반차, 부서장 승인 대기) | 로그인 |
| | GET | `/api/leaves/me?page=&size=` | 내 휴가 신청 목록 (페이지) | 로그인 |
| | GET | `/api/leaves/balance` | 잔여 연차 | 로그인 |
| | PATCH | `/api/leaves/{id}/cancel` | 휴가 신청 취소 (승인 대기일 때만) | 본인 |
| | GET | `/api/leaves/pending?page=&size=` | 승인 대기 목록 | 부서장 |
| | PATCH | `/api/leaves/{id}/approve` | 휴가 승인 | 부서장 |
| | PATCH | `/api/leaves/{id}/reject` | 휴가 반려 | 부서장 |
| 4. 회의실 | GET | `/api/meeting-rooms` | 회의실 목록 (A·B·C실, 정원) | 로그인 |
| | GET | `/api/meeting-rooms/status?date=` | 날짜별 회의실 현황 | 로그인 |
| | GET | `/api/meeting-rooms/available?date=&startTime=&endTime=&attendees=` | 빈 회의실 검색 | 로그인 |
| 4. 예약 | POST | `/api/reservations` | 예약 (사유 포함, 바로 확정) | 로그인 |
| | GET | `/api/reservations/me` | 내 예약 목록 | 로그인 |
| | PUT | `/api/reservations/{id}` | 내 예약 변경 | 본인 |
| | DELETE | `/api/reservations/{id}` | 내 예약 취소 | 본인 |
| 4. 관리자 | GET | `/api/admin/reservations?date=` | 전체 예약 목록 (date 없으면 전체) | 관리자 |
| | DELETE | `/api/admin/reservations/{id}` | 예약 취소 | 관리자 |
| 5. 규정 | GET | `/api/regulations` | 규정 문서 목록 (최근에 올린 순) | 로그인 |
| | POST | `/api/regulations` | 규정 문서 업로드 (txt, 같은 파일 이름이면 바꿔 넣기) | 관리자 |
| | GET | `/api/regulations/search?question=&category=` | 규정 검색 테스트 (질문과 가까운 문단) | 로그인 |
| | DELETE | `/api/regulations/{id}` | 규정 문서 삭제 (벡터도 함께 삭제) | 관리자 |
| 6. 챗봇 | GET | `/api/chat/ask?question=` | 챗봇 질문 (로그인한 직원마다 앞 대화를 기억) | 로그인 |
| | GET | `/api/chat/history` | 내 챗봇 대화 이력 | 로그인 |

## 3. 영역별 상세

### 1. 인증 (담당: 최인하)

#### 회원가입 `POST /api/auth/signup`
요청
```json
{ "email": "new@officemate.com", "password": "password1234", "name": "신입", "phone": "010-1234-5678" }
```
| 필드 | 타입 | 필수 | 규칙 |
|---|---|---|---|
| `email` | String | O | 이메일 형식, 100자 이하, 중복 불가 |
| `password` | String | O | 8자 이상 50자 이하. BCrypt로 암호화해 저장 |
| `name` | String | O | 30자 이하 |
| `phone` | String | | 20자 이하 |

응답 201 `SignupResponse`, `Location: /api/users/{id}`
```json
{ "id": 12, "email": "new@officemate.com", "name": "신입" }
```
- 가입한 직원은 권한 `USER`, 연차 15일, 부서 없음으로 만들어집니다. 부서 배정은 관리자가 합니다.

#### 로그인 `POST /api/auth/login`
요청
```json
{ "email": "new@officemate.com", "password": "password1234" }
```
| 필드 | 타입 | 필수 | 규칙 |
|---|---|---|---|
| `email` | String | O | 이메일 형식 |
| `password` | String | O | |

응답 200 `LoginResponse`
```json
{ "accessToken": "eyJhbGciOiJIUzI1NiJ9..." }
```
- 토큰은 HS256 JWT입니다. 내용은 `sub`(직원 id), `role`(`USER`/`ADMIN`), `exp`(만료, 기본 1시간)입니다.
- 이후 요청에는 `Authorization: Bearer <accessToken>` 헤더를 붙입니다. 누가 요청했는지는 토큰으로 정합니다 (1. 공통 규칙 참고).
- 이메일이 없을 때와 비밀번호가 틀릴 때 같은 401 `INVALID_CREDENTIALS`를 돌려줍니다. 어떤 이메일이 가입됐는지 알 수 없게 하려는 것입니다.
- 서버 설정: `backend/.env`에 `JWT_SECRET`(32자 이상)을 넣습니다. 비워 두면 서버를 켤 때마다 임시 키를 써서, 재시작하면 다시 로그인해야 합니다.

#### 내 정보 `GET /api/users/me`
응답 200 `MyInfoResponse`
```json
{ "id": 8, "email": "jung.minjae@officemate.com", "name": "정민재", "phone": "010-3000-0003", "role": "USER", "annualLeave": 15.0, "departmentName": "개발팀" }
```
- 누구의 정보인지는 토큰의 직원 id로만 정합니다. 다른 사람의 정보는 볼 수 없습니다.
- `annualLeave`는 1년에 받는 연차 일수입니다. 쓰고 남은 연차는 `GET /api/leaves/balance`로 봅니다.
- 부서가 없으면 `departmentName`은 `null`입니다. 비밀번호는 담지 않습니다.
- 프런트는 이 응답의 `name`으로 헤더 이름을, `role`로 관리자 메뉴 표시 여부를 정합니다.
- 토큰의 직원이 DB에 없으면 404 `USER_NOT_FOUND`.

#### 1번 에러 코드
| 코드 | 상태 | 내용 |
|---|---|---|
| `DUPLICATE_EMAIL` | 409 | 이미 사용 중인 이메일 |
| `INVALID_CREDENTIALS` | 401 | 이메일 또는 비밀번호가 올바르지 않음 |

### 2. 조직·직원 (담당: 이병규)

#### 부서 생성·수정 `POST /api/departments`, `PUT /api/departments/{id}`
요청
```json
{ "name": "기획팀", "phone": "02-100-6000" }
```
| 필드 | 타입 | 필수 | 규칙 |
|---|---|---|---|
| `name` | String | O | 50자 이하, 중복 불가 |
| `phone` | String | | 20자 이하 |

응답 (201 생성 / 200 수정) `DepartmentResponse`
```json
{ "id": 6, "name": "기획팀", "phone": "02-100-6000", "managerId": null, "managerName": null }
```

#### 부서장 지정 `PUT /api/departments/{id}/manager`
요청 `{ "userId": 6 }` → 응답 200 `DepartmentResponse`. 그 부서 소속 직원만 지정할 수 있습니다.

#### 부서별 직원 목록·직원 검색
`GET /api/departments/{id}/users`, `GET /api/employees?name=길동&departmentId=3` → 응답 200 `EmployeeResponse[]`
```json
[{ "id": 6, "name": "홍길동", "email": "hong.gildong@officemate.com", "phone": "010-3000-0001", "departmentId": 3, "departmentName": "개발팀" }]
```

#### 부서 배정 `POST /api/departments/{id}/users`
요청 `{ "userIds": [11, 12] }` → 응답 200 `EmployeeResponse[]` (배정된 직원)
- 부서 없는 직원만 배정합니다. 한 명이라도 배정할 수 없으면 전원 취소됩니다.
- 부서를 옮길 때는 `DELETE /api/employees/{id}/department`(204)로 해제한 뒤 배정합니다.
- 배정할 수 있는 직원은 `GET /api/employees/unassigned`로 조회합니다. 응답은 `EmployeeResponse[]`이고 부서는 `null`입니다.

#### 공지 등록 `POST /api/notices`
요청
```json
{ "noticeDate": "2026-12-23", "title": "전사 야유회", "content": "전 직원 참석", "blockLeave": true, "blockReservation": true }
```
| 필드 | 타입 | 필수 | 규칙 |
|---|---|---|---|
| `noticeDate` | 날짜 | O | 지난 날짜 불가 |
| `title` | String | O | 100자 이하 |
| `content` | String | | 1000자 이하 |
| `blockLeave` | Boolean | | 휴가 불가일. 안 보내면 false |
| `blockReservation` | Boolean | | 회의실 예약 불가일. 안 보내면 false |

응답 201 `NoticeResponse` (요청 필드 + `id`)

#### 2번 에러 코드
| 코드 | 상태 | 내용 |
|---|---|---|
| `DEPARTMENT_NOT_FOUND` | 404 | 부서를 찾을 수 없음 |
| `DUPLICATE_DEPARTMENT_NAME` | 409 | 이미 있는 부서 이름 |
| `DEPARTMENT_HAS_USERS` | 409 | 직원이 있는 부서는 삭제 불가 |
| `MANAGER_NOT_IN_DEPARTMENT` | 400 | 부서장은 그 부서 소속이어야 함 |
| `USER_ALREADY_IN_DEPARTMENT` | 409 | 이미 부서가 있는 직원은 배정 불가 |
| `MANAGER_CANNOT_LEAVE_DEPARTMENT` | 409 | 부서장은 부서 해제 불가 |
| `NOTICE_NOT_FOUND` | 404 | 공지를 찾을 수 없음 |
| `PAST_NOTICE_DATE` | 400 | 지난 날짜에는 공지 등록 불가 |

### 3. 휴가 (담당: 이가현)

#### 휴가 규칙
1. 연차(`ANNUAL`)는 시작일과 종료일을 포함해 하루 단위로 셉니다. 반차(`HALF_DAY`)는 하루만, 0.5일입니다.
2. 지난 날짜는 신청할 수 없고, 종료일이 시작일보다 빠르면 안 됩니다.
3. 휴가 불가 공지(`blockLeave: true`)가 있는 날이 포함되면 신청할 수 없습니다.
4. 기존 휴가와 기간이 겹치면 안 됩니다.
5. 잔여 연차보다 많이 신청할 수 없습니다. 승인할 때도 다시 확인합니다.
6. 소속 부서에 부서장이 있어야 신청할 수 있고, 같은 부서의 부서장만 승인·반려합니다.
7. 승인 대기(`PENDING`)일 때만 본인이 취소할 수 있습니다.

상태: `PENDING`(승인 대기) → `APPROVED`(승인) / `REJECTED`(반려) / `CANCELLED`(취소)

#### 휴가 신청 `POST /api/leaves`
요청
```json
{ "leaveType": "ANNUAL", "startDate": "2026-12-28", "endDate": "2026-12-29", "reason": "개인 사유" }
```
| 필드 | 타입 | 필수 | 규칙 |
|---|---|---|---|
| `leaveType` | `ANNUAL`·`HALF_DAY` | O | |
| `startDate`, `endDate` | 날짜 | O | 오늘부터. 지난 날짜면 400 `INVALID_INPUT` |
| `reason` | String | O | 500자 이하 |

응답 201 `LeaveResponse`
```json
{
  "id": 1, "userId": 8, "userName": "정민재", "leaveType": "ANNUAL",
  "startDate": "2026-12-28", "endDate": "2026-12-29", "days": 2, "reason": "개인 사유",
  "status": "PENDING", "createdAt": "2026-12-16T15:00:00"
}
```

#### 내 신청 목록 `GET /api/leaves/me`, 승인 대기 목록 `GET /api/leaves/pending`
페이지 응답입니다. `page`(0부터), `size`(기본 10)를 쿼리로 보냅니다. 최근 신청 순이고, 목록은 응답의 `content`에 `LeaveResponse[]`로 들어 있습니다.

#### 취소·승인·반려 `PATCH /api/leaves/{id}/cancel`, `/approve`, `/reject`
본문 없이 보냅니다. 응답 200 `LeaveResponse` (바뀐 `status`)

#### 잔여 연차 `GET /api/leaves/balance`
응답 200
```json
{ "totalDays": 15, "usedDays": 2, "remainingDays": 13 }
```

#### 3번 에러 코드
| 코드 | 상태 | 내용 |
|---|---|---|
| `LEAVE_NOT_FOUND` | 404 | 휴가 신청 내역이 없음 |
| `INVALID_LEAVE_DATE` | 400 | 종료일이 시작일보다 빠름 |
| `INVALID_HALF_DAY` | 400 | 반차를 이틀 이상 신청 |
| `INSUFFICIENT_LEAVE` | 400 | 잔여 연차 부족 |
| `LEAVE_BLOCKED` | 400 | 휴가 불가일 포함 |
| `NO_APPROVER` | 400 | 부서장이 없어 신청 불가 |
| `NOT_MANAGER` | 403 | 승인·반려 권한 없음 |
| `LEAVE_ACCESS_DENIED` | 403 | 남의 휴가 신청 변경 |
| `LEAVE_OVERLAP` | 409 | 기간이 겹치는 휴가가 있음 |
| `INVALID_LEAVE_STATUS` | 409 | 지금 상태에서는 변경 불가 (예: 이미 승인된 휴가 취소) |

### 4. 회의실 (담당: 김민진)

회의실은 엔티티가 아니라 고정 enum입니다. 요청과 응답에는 코드(`A`, `B`, `C`)를 씁니다.

| 코드 | 이름 | 정원 |
|---|---|---|
| `A` | A실 | 4명 |
| `B` | B실 | 8명 |
| `C` | C실 | 12명 |

#### 예약 규칙 (예약과 변경에 똑같이 적용)
1. 같은 회의실에 시간이 겹치는 확정 예약이 있으면 안 됩니다. 앞 예약이 끝나는 시각에 바로 이어서 예약하는 것은 됩니다. (10:00~11:00 다음 11:00~12:00 가능)
2. 운영 시간 09:00~18:00 안이어야 합니다.
3. 한 번에 최대 2시간입니다.
4. 참석 인원이 회의실 정원 이하여야 합니다.
5. 지난 시간은 예약할 수 없습니다.
6. 회의실 불가 공지(`blockReservation: true`)가 있는 날은 예약할 수 없습니다.
7. 승인 절차 없이 바로 확정(`RESERVED`)됩니다. 관리자는 승인 없이 취소만 합니다.
8. 이미 시작했거나 지난 예약은 변경·취소할 수 없습니다.

#### 회의실 목록 `GET /api/meeting-rooms`
응답 200
```json
[{ "code": "A", "name": "A실", "capacity": 4 }, { "code": "B", "name": "B실", "capacity": 8 }, { "code": "C", "name": "C실", "capacity": 12 }]
```

#### 날짜별 회의실 현황 `GET /api/meeting-rooms/status?date=2026-12-22`
회의실마다 그날 확정 예약을 시간순으로 줍니다. 예약이 없는 회의실도 빈 목록으로 나옵니다. 다른 직원 예약도 보이므로 사유와 인원은 빼고 시간과 예약자만 보여 줍니다.

응답 200
```json
{
  "date": "2026-12-22",
  "blockedByNotice": false,
  "rooms": [
    { "code": "A", "name": "A실", "capacity": 4,
      "reservations": [{ "reservationId": 2, "startTime": "14:00:00", "endTime": "15:00:00", "userName": "관리자" }] },
    { "code": "B", "name": "B실", "capacity": 8, "reservations": [] },
    { "code": "C", "name": "C실", "capacity": 12, "reservations": [] }
  ]
}
```
`blockedByNotice`가 `true`면 회의실 불가 공지가 있는 날입니다.

#### 빈 회의실 검색 `GET /api/meeting-rooms/available`
| 파라미터 | 필수 | 예시 | 설명 |
|---|---|---|---|
| `date` | O | `2026-12-22` | 날짜 |
| `startTime` | O | `14:00` | 시작 |
| `endTime` | O | `15:00` | 종료 |
| `attendees` | | `5` | 참석 인원 (기본 1) |

응답 200 `MeetingRoom[]`: 그 시간에 예약이 없고 인원이 들어가는 회의실. 회의실 불가일이면 빈 목록입니다. 시간 규칙(2~5번)을 어기면 해당 에러가 납니다.
6번 챗봇은 같은 기능을 `ReservationService.findAvailableRooms(date, startTime, endTime, attendees)`로 호출합니다.

#### 예약 `POST /api/reservations`, 변경 `PUT /api/reservations/{id}`
요청 (변경도 같은 형식, 바꾸지 않는 값도 모두 보냄)
```json
{ "meetingRoom": "A", "date": "2026-12-22", "startTime": "14:00", "endTime": "15:00", "attendees": 4, "reason": "주간 회의" }
```
| 필드 | 타입 | 필수 | 규칙 |
|---|---|---|---|
| `meetingRoom` | `A`·`B`·`C` | O | |
| `date` | 날짜 | O | |
| `startTime`, `endTime` | 시간 | O | 예약 규칙 1~6번 |
| `attendees` | Integer | O | 1 이상, 정원 이하 |
| `reason` | String | O | 200자 이하 |

응답 (201 예약 / 200 변경) `ReservationResponse`
```json
{
  "id": 1, "meetingRoom": "A", "meetingRoomName": "A실", "date": "2026-12-22",
  "startTime": "14:00:00", "endTime": "15:00:00", "attendees": 4, "reason": "주간 회의",
  "status": "RESERVED", "userId": 8, "userName": "정민재"
}
```
변경할 때는 시간 겹침 검사에서 바꾸려는 예약 자신을 뺍니다. (14:00~15:00을 14:00~16:00으로 늘리기 가능)

#### 내 예약 목록 `GET /api/reservations/me`
응답 200 `ReservationResponse[]` (최근 날짜부터). 취소한 예약도 `status: "CANCELED"`로 남아 있습니다.
6번 챗봇은 `ReservationService.getMyReservations(userId)`로 호출합니다.

#### 내 예약 취소 `DELETE /api/reservations/{id}`, 관리자 취소 `DELETE /api/admin/reservations/{id}`
응답 204. 데이터는 지우지 않고 `CANCELED` 상태로 바꿉니다.

#### 전체 예약 목록 (관리자) `GET /api/admin/reservations?date=2026-12-22`
응답 200 `ReservationResponse[]`. `date`가 없으면 모든 날짜입니다.

#### 4번 에러 코드
| 코드 | 상태 | 내용 |
|---|---|---|
| `RESERVATION_NOT_FOUND` | 404 | 예약을 찾을 수 없음 |
| `INVALID_TIME_RANGE` | 400 | 종료 시간이 시작 시간보다 빠르거나 같음 |
| `OUTSIDE_OPERATING_HOURS` | 400 | 09:00~18:00 밖 |
| `EXCEEDS_MAX_DURATION` | 400 | 2시간 초과 |
| `EXCEEDS_CAPACITY` | 400 | 정원 초과 (메시지에 회의실 정원 포함) |
| `PAST_RESERVATION_TIME` | 400 | 지난 시간 예약 |
| `PAST_RESERVATION_CANCEL` | 400 | 이미 시작했거나 지난 예약 취소 |
| `PAST_RESERVATION_CHANGE` | 400 | 이미 시작했거나 지난 예약 변경 |
| `NOT_RESERVATION_OWNER` | 403 | 남의 예약 변경·취소 |
| `ADMIN_ONLY` | 403 | 관리자 전용 기능 |
| `RESERVATION_BLOCKED_BY_NOTICE` | 409 | 회의실 불가 공지가 있는 날 |
| `RESERVATION_TIME_CONFLICT` | 409 | 같은 회의실 시간 겹침 |
| `ALREADY_CANCELED` | 409 | 이미 취소된 예약 |

### 5. 규정 문서 (담당: 이다영)

#### 규정 문서 목록 `GET /api/regulations`
응답 200 (최근에 올린 순)
```json
[{ "id": 1, "fileName": "회의실_이용_규정.txt", "category": "MEETING_ROOM", "categoryLabel": "회의실", "uploadedAt": "2026-12-16T15:00:00" }]
```
분류(`category`): `HR`(인사), `ORGANIZATION`(조직), `LEAVE`(휴가), `MEETING_ROOM`(회의실), `SECURITY_IT`(보안·IT), `WELFARE`(복리후생)

#### 규정 문서 업로드 `POST /api/regulations` (관리자)
요청은 `multipart/form-data`입니다.

| 칸 | 필수 | 규칙 |
|---|---|---|
| `file` | O | txt 파일만 (이름이 `.txt`로 끝나야 함). 내용이 비면 안 됨 |
| `category` | O | 위 분류 값 중 하나 (예: `MEETING_ROOM`) |

응답 201 `RegulationDocumentResponse` (목록과 같은 형식), `Location: /api/regulations/{id}`
- 파일을 500토큰 크기의 문단으로 나눠 PGvector에 넣습니다.
- 같은 파일 이름이 이미 있으면 새 문서로 넣은 뒤 예전 문서와 그 벡터를 지웁니다 (바꿔 넣기).
- 관리자가 아니면 403 `FORBIDDEN`.

#### 규정 검색 테스트 `GET /api/regulations/search?question=비밀번호는 며칠마다 바꾸나요&category=SECURITY_IT`
| 파라미터 | 필수 | 규칙 |
|---|---|---|
| `question` | O | 비어 있으면 안 됨 |
| `category` | X | 주면 그 분류 문서에서만 찾음 |

응답 200: 질문과 가까운 문단 최대 4개
```json
[{ "documentId": 1, "fileName": "보안_IT_규정.txt", "category": "SECURITY_IT", "categoryLabel": "보안·IT", "content": "제3조 (비밀번호) ...", "score": 0.83 }]
```
- `score`는 질문과 가까운 정도입니다 (0~1, 클수록 가까움).

#### 규정 문서 삭제 `DELETE /api/regulations/{id}` (관리자)
응답 204. 그 문서의 벡터도 함께 지웁니다. 관리자가 아니면 403 `FORBIDDEN`.

#### 5번 에러 코드
| 코드 | 상태 | 언제 |
|---|---|---|
| `REGULATION_DOCUMENT_NOT_FOUND` | 404 | 없는 규정 문서 삭제 |
| `MISSING_REGULATION_FILE` | 400 | `file` 없이 업로드 |
| `EMPTY_REGULATION_FILE` | 400 | 내용이 없는 파일 업로드 |
| `UNSUPPORTED_REGULATION_FILE` | 400 | txt가 아닌 파일 업로드 |
| `EMPTY_SEARCH_QUESTION` | 400 | 빈 질문으로 검색 |

### 6. AI 챗봇 (담당: 김유진)

#### 챗봇 질문 `GET /api/chat/ask?question=회의실은 몇 시까지 예약할 수 있어?`
| 파라미터 | 필수 | 규칙 |
|---|---|---|
| `question` | O | 비어 있으면 안 됨, 300자 이하 |

- 대화 기억은 로그인한 직원마다 따로 합니다. 예전의 `conversationId` 파라미터는 보내도 쓰지 않습니다.

응답 200: JSON이 아니라 **답변 문자열**입니다. `backend/.env`에 `OPENAI_API_KEY`가 있어야 합니다.
- 승인, 휴가 신청, 회의실 예약, 공지 게시처럼 **데이터를 바꾸는 요청은 처리하지 않고** 이용할 화면이나 담당자를 안내합니다. 이때도 응답은 200입니다.
- 공지 **초안**은 써 줍니다. 게시는 관리자가 공지 관리 화면에서 직접 합니다.
- 직원 한 명이 1분에 10번, 하루 30,000토큰까지 쓸 수 있습니다. 하루 사용량은 한국 시간 자정에 초기화됩니다.

#### 내 대화 이력 `GET /api/chat/history`
응답 200: 로그인한 직원 본인의 질문과 답변 (오래된 순)
```json
[{ "role": "user", "content": "회의실은 몇 시까지 예약할 수 있어?" }, { "role": "assistant", "content": "18시까지 예약할 수 있습니다." }]
```
- `role`은 `user`(질문) 또는 `assistant`(답변)입니다.
- 다른 사람의 이력은 볼 수 없습니다. `conversationId`, `userId`를 보내도 쓰지 않습니다.
- 대화가 없으면 `[]`.

#### 6번 에러 코드
| 코드 | 상태 | 내용 |
|---|---|---|
| `CHAT_RATE_LIMIT` | 429 | 1분에 10번을 넘게 질문 (메시지에 다시 질문할 수 있는 시각 포함) |
| `CHAT_TOKEN_LIMIT` | 429 | 하루 토큰을 모두 사용 (메시지에 다시 충전되는 시각 포함) |
| `CHAT_IN_PROGRESS` | 429 | 앞 질문의 답변을 만드는 중에 또 질문 |

## 4. 테스트용 초기 데이터

앱을 켜면 `DataInitializer`가 넣는 데이터입니다. (부서가 하나도 없을 때만 넣습니다. 처음부터 다시 넣으려면 DB를 비우고 켜세요)

| id | 이름 | 이메일 | 권한 |
|---|---|---|---|
| 1 | 관리자 | admin@officemate.com | ADMIN |
| 6 | 홍길동 | hong.gildong@officemate.com | USER (개발팀 부서장) |
| 8 | 정민재 | jung.minjae@officemate.com | USER (개발팀) |

- 나머지 직원과 부서는 `global/runner/DataInitializer.java`를 보세요.
- Postman 컬렉션의 변수 `userId`(8), `managerId`(6), `adminId`(1)가 이 세 명입니다. "1. 인증" 폴더의 `로그인 (샘플 직원)`, `로그인 (부서장)`, `로그인 (관리자)`가 각각 이 세 명으로 로그인합니다.
- 모든 직원의 비밀번호는 `password1234`입니다.
- Postman은 먼저 "1. 인증" 폴더의 로그인 3개를 보내세요. 받은 토큰이 `accessToken`, `managerAccessToken`, `adminAccessToken` 변수에 저장되고, 다른 요청에 자동으로 붙습니다. 이름에 `(부서장)`, `(관리자)`가 붙은 요청은 그 토큰을 씁니다. 토큰은 1시간 뒤 만료되니 401 `INVALID_TOKEN`이 나면 다시 로그인하세요.
- 12/24 "종무식 안내" 공지가 들어 있습니다 (휴가 불가, 회의실 예약은 가능).
- `ddl-auto=update`라서 서버를 껐다 켜도 데이터가 남습니다.
