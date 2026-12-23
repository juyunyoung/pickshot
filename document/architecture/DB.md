# 픽샷 DB 설계 (Firestore + Cloud Storage)

- 문서 버전: v0.1 (초안) · 작성일: 2026-12-16
- 참고: 기억의 캡슐 `docs/backend/memory_capsule_db_spec_v0.5.md` 형식 (최상위 컬렉션 + 소유자 필드, 서버만 접근)

## 0. 원칙 [제안]

- Firestore 보안 규칙·Storage 규칙은 **전부 차단** (`allow read, write: if false`). 서버(Admin SDK)만 접근
- 사용자 데이터는 **최상위 컬렉션 + `owner_uid` 필드**. 서버가 모든 읽기·쓰기에서 `owner_uid == 요청 UID` 검사
- 문서 ID: 서버가 만든 무작위 ID. 하루 단위 집계 등 정해진 키만 규칙 ID (`{uid}_{yyyyMMdd}`)
- 공통 필드: `created_at`, `updated_at` (서버 시각), 사용자가 지우면 문서와 파일을 바로 삭제 (1단계 구현, 소프트 삭제 안 씀)
- 필드 이름은 snake_case (기억의 캡슐과 동일)
- 시각은 Timestamp, 날짜 키는 Asia/Seoul 기준

## 1. 회원 (0단계)

### `users/{uid}`
| 필드 | 설명 |
|---|---|
| `email`, `email_verified`, `is_private_relay_email` | 애플 중계 주소 여부 포함 |
| `display_name`, `given_name`, `family_name` | SNS 기본정보 합집합 |
| `nickname`, `profile_image_path` | 앱 프로필 |
| `locale` | 언어 |
| `providers` | `["google","apple","kakao","facebook","password"]` |
| `caption_theme` | 기본 테마 (`europe·gag·oriental·plain·manga`) |
| `role` | `user` (관리자는 커스텀 클레임과 같이 기록) |
| `status` | `active·deleting·deleted` |
| `avatar` | 4단계: `{ image_path, prompt, seed, traits }` |

### `consents/{uid}/items/{id}`
약관·개인정보·마케팅 동의 이력 (`type`, `version`, `granted`, `created_at`). 기억의 캡슐과 같은 이력 + 최신 상태 방식

### `devices/{deviceId}`
`owner_uid`, `platform`(ios·android), `fcm_token`, `app_version`, `last_seen_at`

## 2. 친구 집·친구·앨범 (1단계)

### `houses/{houseId}`
`owner_uid`, `title`, `cover_image_path`, `cover_thumb_path`, `memo`. 친구 수는 저장하지 않고 `characters` 에서 센다

### `characters/{characterId}`
| 필드 | 설명 |
|---|---|
| `owner_uid`, `house_id` | |
| `name`, `memo` | 메모는 '만화' 테마 말투에도 사용 |
| `cover_image_path`, `cover_thumb_path` | 사용자가 올린 이미지만 |
| `affinity` | 호감도 (서버만 증가) |
| `is_favorite` | 최애 표시 (포토카드 대상) |
| `photo_count`, `pocket_count` | 집계 |

### `photos/{photoId}` (PRD의 `character_photos`)
| 필드 | 설명 |
|---|---|
| `owner_uid`, `character_id` | |
| `source` | `upload·frame_shot·composite·photocard` |
| `image_path`, `thumb_path`, `width`, `height` | |
| `frame_id` | 프레임 촬영일 때 |
| `caption`, `caption_theme`, `captioned_at` | 있으면 포켓북 수록 (F-17) |
| `quote`, `quote_source` | 포토카드 대사, `typed·ocr·ai` (F-18) |
| `pocket_order` | 포켓북 정렬 키 (기본 `captioned_at`) |

### `affinity_events/{photoId}_{type}`
호감도 중복 적립 방지 (같은 사진은 한 번). 사진을 지워도 이미 쌓인 호감도는 그대로. `owner_uid`, `character_id`, `type`, `points`

## 3. 프레임·포켓북 (2단계)

### `frames/{frameId}`
`owner_uid`, `character_id`, `template_id`, `layout`(1컷·네컷·폴라로이드·스티커), `layers`(JSON: 위치·크기·회전·문구·날짜), `overlay_path`(합성용 PNG), `cutout_path`, `background_path`

### 포켓북
별도 컬렉션 없이 `photos` 에서 `owner_uid + character_id + caption 있음` 을 `pocket_order` 순으로 4장씩 조회 [제안]. 한 쪽 = 4칸 (PRD 확인 필요 항목)

### AI 사용 횟수 (`plans` · `subscriptions` · `ai_usage_counters` · `ai_usage_events` · `credit_grants`)
요금제·단위(일·주·월·평생)별 횟수 → [AI-QUOTA.md](./AI-QUOTA.md) 6장

## 4. 관리자 콘텐츠 (2단계부터) — [ADMIN.md](./ADMIN.md)

| 컬렉션 | 내용 |
|---|---|
| `frame_templates/{id}` | 틀 이름, `layout`, `image_path`(콘텐츠 버킷), 슬롯 좌표, `sort_order`, `is_active` |
| `themes/{themeKey}` | 테마 5종: 표시 이름, 액자·벽 이미지, 포토카드 디자인, 문장 말투 프롬프트(서버 전용 필드) |
| `stickers/{id}` | 프레임 꾸미기 스티커 [제안] |
| `banners/{id}` · `notices/{id}` | 홈 배너·공지 (히바와 동일) |
| `app_config/{key}` | `limits`(AI 한도), `min_version`, 기능 스위치 |
| `app_releases/{id}` | OTA 번들 (5단계) |
| `admin_menu_permissions/{role}_{menu}` | 역할별 메뉴 권한 (히바와 동일) |
| `reports/{id}` | 신고 (5단계) |

## 5. 4~5단계 자리 (참고)

| 컬렉션 | 내용 |
|---|---|
| `diaries/{id}` + `diaries/{id}/panels/{n}` | 일기·4컷, `embedding` 벡터 필드 (5단계 검색) |
| `jobs/{jobId}` | `owner_uid`, `type`, `status`, `progress`, `error_code`, `result_ref` |
| `memories/{id}` | 일기 속 인물·장소·외형 |
| `social_connections/{id}` | SNS 연결 (토큰은 `social_tokens/{id}`, 서버 전용·암호화) |
| `push_outbox/{id}` | 푸시 발송 대기 (Functions 처리) |

## 6. Cloud Storage

| 버킷 | 공개 | 경로 |
|---|---|---|
| `pickshot-dev-user` | **비공개**, 서명 URL만 | `tmp/{uid}/{uploadId}` (24시간) · `users/{uid}/profile/…` · `users/{uid}/houses/{houseId}/…` · `users/{uid}/characters/{characterId}/photos/{photoId}.jpg` (+`_thumb`) · `users/{uid}/frames/{frameId}/…` |
| `pickshot-dev-content` | 읽기 공개 [확정 A4] | `templates/…` · `themes/{key}/…` · `stickers/…` · `banners/…` · `ota/…` |

- 탈퇴 시 `users/{uid}/` 전체 삭제
- 업로드 허용: jpg·png·webp·heic, 사진 20MB 이하 [제안]

## 7. 인덱스 (예시)

| 컬렉션 | 필드 |
|---|---|
| `photos` | `owner_uid` ↑, `character_id` ↑, `created_at` ↓ (앨범) |
| `photos` | `owner_uid` ↑, `created_at` ↓ (홈 최근 사진) |
| `photos` | `owner_uid` ↑, `character_id` ↑, `captioned_at` ↑ (포켓북) |
| `frames` | `owner_uid` ↑, `updated_at` ↓ |

`houses`(100개)·`characters`(300명)는 개수 한도가 있어 한 번에 읽고 서버에서 정렬한다 (인덱스 필요 없음).

## 8. PRD 테이블 대응

| PRD (Postgres) | Firestore |
|---|---|
| `profiles` | `users` + `consents` |
| `houses` · `characters` | 같음 |
| `character_photos` | `photos` |
| `frames` · `frame_templates` | 같음 |
| `diaries` · `diary_panels` · `diary_embeddings` | `diaries` + 하위 `panels`, 벡터는 필드 |
| `memories` · `memory_facts` | `memories` |
| `jobs` · `ai_usage` · `app_releases` · `admin_menu_permissions` | 같음 |
| `social_connections` · `social_connection_tokens` · `social_posts` | `social_connections` · `social_tokens` · `social_posts` |
