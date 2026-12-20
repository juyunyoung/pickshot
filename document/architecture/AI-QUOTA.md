# AI 사용 횟수·요금제 설계

- 작성일: 2026-12-20
- 관련: [PRD.md](../PRD.md) 8.3 · 결정 #15, [DB.md](./DB.md), [BACKEND.md](./BACKEND.md) 6장, [ADMIN.md](./ADMIN.md)

> 표시: **[확정]** 정해진 것 / **[제안]** 이 문서에서 처음 제안한 것(검토 필요)

## 1. 목표 [확정]
- 지금은 무료로 쓰되, **나중에 유료로 바꿀 때 코드를 고치지 않고 설정만 바꾸면** 되게 한다.
- 정할 수 있어야 하는 것: 기본(무료) 횟수, 제한 단위(일·주·월·기간 없는 횟수), 기능별·단위별 사용 가능 횟수.

## 2. 용어

| 용어 | 뜻 |
|---|---|
| 기능 키 | AI를 쓰는 기능 하나. 횟수를 따로 센다 |
| 요금제 (plan) | 기능 키마다 "단위 + 한도" 규칙 묶음. 무료·유료 등 |
| 규칙 (rule) | 예: `comic` 을 **주** 단위로 **3회** |
| 충전권 (grant) | 기간 없이 산 횟수. 예: 만화 10회권. 요금제 한도를 다 쓴 뒤 사용 |
| 사용 기록 (event) | AI 호출 한 번의 차감·확정·되돌림 기록 |

## 3. 기능 키 [제안]

| 키 | 기능 | 단계 |
|---|---|---|
| `caption` | 한 줄 문장 (F-17), 캐릭터 말투 대사 (F-18) | 2 |
| `ocr` | 말풍선 읽기 (F-18) | 2 |
| `background` | AI 배경 생성 (F-06 선택) | 2 |
| `composite` | AI 합성 사진 (F-08) | 3 |
| `avatar` | 내 아바타 생성 (F-09) | 4 |
| `comic` | 4컷 만화 일기 (F-10) | 4 |

배경 지우기(누끼)는 기기 안에서 처리하므로 횟수를 세지 않는다.

## 4. 단위 [제안]

| 단위 | 기간 키 예시 | 초기화 시각 |
|---|---|---|
| `day` | `d2026-12-20` | 매일 00:00 (한국 시간) |
| `week` | `w2026-W51` | 매주 월요일 00:00 (ISO 주) |
| `month` | `m2026-12` | 매월 1일 00:00 |
| `none` | `all` | 초기화 없음 (평생·충전형) |

- 한 기능에 규칙을 **여러 개** 둘 수 있고, **모두 통과해야** 쓸 수 있다. 예: `comic` 하루 1회 + 주 3회.
- 기준 시간대는 `Asia/Seoul` 하나로 고정 (해외 출시 때 다시 검토).

## 5. 요금제 [확정 — 무료 기간 기본값]

| 기능 | 무료 `free` (지금) | 유료 `plus` (나중, 예시) |
|---|---|---|
| `caption` | **하루 2** | 하루 50 |
| `ocr` | **하루 2** | 하루 50 |
| `background` | **하루 2** | 하루 20 |
| `composite` | **하루 2** | 하루 20 |
| `avatar` | **하루 2** | 월 10 |
| `comic` | **하루 2** | 하루 3 + 월 60 |

- 무료 기간에는 **모든 AI 기능을 기능별로 하루 2회** 쓴다 [확정]. 유료 전환 때 `plus` 등 요금제를 추가하고 숫자는 관리자에서 바꾼다.
- 출시 전까지는 모두 `free` 요금제. 유료는 결제(5단계 이후)가 붙을 때 연다.
- 비용 보호용 **전체 상한**: `app_config/limits.global_daily_cap` — 서비스 전체 하루 AI 호출 수. 넘으면 모든 사용자에게 잠시 중단 안내.

## 6. 데이터 (Firestore) [제안]

### `plans/{planId}` — 관리자 편집
```
name: "무료", is_default: true, is_active: true, sort_order: 0
rules: {
  caption: [{ period: "day", limit: 2 }],
  comic:   [{ period: "day", limit: 2 }],
  avatar:  [{ period: "day", limit: 2 }],
  ...
}
```
- 규칙이 없는 기능 키 = 사용 불가 (0회). `limit: -1` = 무제한.

### `subscriptions/{uid}` — 서버 전용
`plan_id`, `source`(`default`·`admin`·`apple`·`google`), `started_at`, `expires_at`(없으면 계속), `updated_at`
- 문서가 없거나 만료되면 `is_default` 요금제로 본다.

### `credit_grants/{grantId}` — 서버 전용
`owner_uid`, `feature`, `total`, `used`, `expires_at`, `source`(`purchase`·`event`·`admin`), `created_at`

### `ai_usage_counters/{uid}_{feature}_{periodKey}` — 서버 전용
`owner_uid`, `feature`, `period`, `period_key`, `count`, `updated_at`
- 기존 `ai_usage/{uid}_{yyyyMMdd}` 를 대신한다 (주·월·평생을 같은 방식으로 셈).

### `ai_usage_events/{requestId}` — 서버 전용
`owner_uid`, `feature`, `status`(`reserved`·`committed`·`refunded`), `source`(`plan`·`grant`), `grant_id`, `counter_ids[]`, `created_at`, `settled_at`
- `requestId` 는 앱이 만든 값 → 같은 요청을 두 번 보내도 한 번만 차감 (중복 방지).

## 7. 차감 흐름 [제안]

1. **예약 (트랜잭션)**: 요금제 규칙을 모두 확인 → 남아 있으면 해당 카운터를 +1, 없으면 유효한 충전권(만료 빠른 것부터)에서 `used` +1 → `ai_usage_events` 를 `reserved` 로 저장. 둘 다 없으면 거절.
2. **AI 호출**: 트랜잭션 밖에서 Gemini 호출.
3. **확정 / 되돌림**: 성공하면 `committed`. 실패·안전 필터 차단이면 `refunded` 로 바꾸고 카운터·충전권을 되돌린다.
4. **남은 예약 정리**: 10분 넘게 `reserved` 인 기록은 정리 작업이 되돌린다 (서버가 중간에 죽은 경우).
5. **4컷 만화 (비동기)**: 작업을 만들 때 예약, 작업이 끝날 때 확정, 실패하면 되돌림.

## 8. API [제안]

| API | 내용 |
|---|---|
| `GET /ai/usage` | 기능별 남은 횟수: 규칙마다 `limit`·`used`·`remaining`·`resets_at`, 충전권 합계, 현재 요금제 |
| AI 기능 API 공통 | 요청 헤더 `Idempotency-Key`(= `requestId`) |
| 한도 초과 응답 | `429` + `error_code: AI_QUOTA_EXCEEDED`, `feature`, `period`, `resets_at` → 앱이 "다음 초기화 시각" 안내 |
| 전체 상한 초과 | `503` + `error_code: AI_TEMPORARILY_UNAVAILABLE` |

- 앱 표시: **나의 계정** 에 기능별 남은 횟수, AI 버튼 옆에 "오늘 3회 남음" 같은 작은 표시.

## 9. 관리자 [제안]

| 메뉴 | 내용 | 단계 |
|---|---|---|
| 요금제 | 요금제 추가·수정, 기능별 규칙(단위·한도) 편집, 기본 요금제 지정 | 2 |
| 전체 상한 | `global_daily_cap` | 2 |
| 회원 요금제 | 특정 회원 요금제 변경·충전권 지급 (테스트·이벤트용) | 5 |
| AI 사용량 | 기능별·일별 집계 | 5 |

- 요금제 변경은 저장 즉시 적용 (서버 캐시 1분). 이미 쓴 횟수는 그대로, 한도만 바뀐다.

## 10. 유료 전환 때 할 일 (나중) [제안]
- 인앱결제(애플·구글) 구독 → 서버가 영수증 검증 → `subscriptions/{uid}` 갱신. 충전권은 소모성 상품 → `credit_grants` 생성.
- 위 구조는 그대로 두고 **결제 연결만 추가**하면 된다.

## 11. 단계별 구현 [제안]
- **2단계**: 기능 키 `caption`·`ocr`·`background`, `plans`(무료 1개)·`ai_usage_counters`·`ai_usage_events`, 예약·확정·되돌림, `GET /ai/usage`, 관리자 요금제 메뉴
- **3~4단계**: `composite`·`avatar`·`comic` 키 추가 (설정만)
- **5단계 이후**: `subscriptions` 결제 연동, `credit_grants`, 회원 요금제·사용량 메뉴
