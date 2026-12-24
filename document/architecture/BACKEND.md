# 픽샷 백엔드 아키텍처

- 문서 버전: v0.1 (초안) · 작성일: 2026-12-16
- 참고: 기억의 캡슐 `memory-capsule-cloud` 의 `docs/architecture/backend-architecture.md` 구조 (코드는 복사하지 않음)

## 1. 기술 스택 [제안]

| 기술 | 역할 |
|---|---|
| Java 21 / Spring Boot 4.2.x (3.5는 2026-06 무료 지원 종료라 4로 시작) | 단일 백엔드 (모듈형 모놀리스) |
| Gradle Wrapper | 빌드·테스트 |
| Spring Web MVC / Validation | HTTP·DTO 검증 |
| Spring Security + Firebase Admin SDK | Firebase ID 토큰 검증 → UID 인증 주체 |
| Google Cloud Firestore (Admin SDK) | 데이터 저장 |
| Google Cloud Storage (Java 클라이언트) | 서명 URL 발급, 파일 이동·삭제 |
| Gemini API (Google Gen AI Java SDK) | 한 줄 문장·말풍선 읽기·배경 생성 (4단계: 만화) |
| springdoc-openapi | API 문서 → 앱·관리자 타입 생성 |
| Actuator | `/actuator/health`만 공개 |
| JUnit 5 / Mockito / Firebase 에뮬레이터 | 테스트 |
| Docker → Cloud Run (asia-northeast3) | 실행 |
| Cloud Functions (Node 22) | FCM 발송, 예약 정리 |
| Secret Manager | Gemini·카카오·메타 키 |

## 2. 패키지 구조 [제안]

도메인 안에 controller / service / repository / dto 를 둔다. 빈 계층을 미리 만들지 않는다.

```
server/src/main/java/com/daljoalab/pickshot/
├─ global/
│  ├─ config/        보안 필터 체인, Firebase 초기화, OpenAPI, 프로필(local|dev|prod)
│  ├─ security/      FirebaseAuthenticationFilter, FirebasePrincipal, AdminRoleGuard
│  ├─ persistence/   DocumentStore(트랜잭션 계약) + Firestore 어댑터
│  ├─ storage/       StorageGateway (서명 URL·이동·삭제)
│  └─ exception/     한국어 error.code/message, 민감정보 미노출
├─ account/      회원·프로필·동의·기기(FCM 토큰)·탈퇴          (0단계)
├─ auth/         카카오 토큰 → Firebase 커스텀 토큰             (0단계)
├─ house/        친구 집 (작품)                                 (1단계)
├─ character/    친구 (캐릭터), 호감도·순위                     (1단계)
├─ photo/        캐릭터 앨범, 업로드 확정, 호감도 이벤트         (1단계)
├─ frame/        사용자 프레임, 프레임 촬영 결과 등록            (2단계)
├─ pocketbook/   한 줄 문장(캡션), 포토카드, 포켓북 조회         (2단계)
├─ ai/           GeminiClient, AiUsageService(일일 횟수)        (2단계)
├─ content/      관리자 콘텐츠 조회(앱용): 프레임 틀·테마·배너·공지 (2단계)
├─ admin/        /admin/** 콘텐츠 업로드·회원·신고·사용량·앱 업데이트 (2단계 일부, 5단계)
├─ release/      앱 버전·OTA 확인                               (5단계)
├─ job/          AI 작업 큐 (만화 일기)                          (4단계)
├─ diary/        아바타·일기·4컷                                 (4단계)
└─ sns/          SNS 연결·게시                                   (5단계)
```

규칙 (기억의 캡슐과 동일)
- Controller는 Firestore·Storage·Gemini를 직접 부르지 않는다.
- 다른 도메인 저장소를 직접 만지지 않고 그 도메인 서비스를 부른다.
- 외부 호출(Gemini)은 DB 트랜잭션 밖에서 하고, 저장 전에 소유권·횟수를 다시 검사한다.

## 3. 인증 [확정: 로그인 수단 / 제안: 방식]

| 수단 | 방식 |
|---|---|
| 구글·애플·페이스북 | Firebase Auth 기본 제공자. 앱은 네이티브 로그인 플러그인으로 자격 증명을 받아 Firebase에 로그인 |
| 이메일 | Firebase 이메일/비밀번호 + 이메일 인증 메일 |
| 카카오 [확정 A2] | 앱이 카카오 SDK로 받은 access token → `POST /auth/kakao` → 서버가 카카오 사용자 정보 API로 확인 → Firebase **커스텀 토큰** 발급 (UID: `kakao:{id}`) |

- 카카오 커스텀 토큰은 다른 로그인 수단과 함께 쓰는 방식. iOS는 애플 로그인 필수 (App Store 심사 기준)
- 모든 API는 `Authorization: Bearer <Firebase ID token>` 필수 (예외: `/actuator/health`, `/auth/kakao`)
- 로그인 직후 앱이 `PUT /users/me` 호출 → `users/{uid}` 생성·갱신 (SNS 기본정보 합집합은 토큰 클레임 + 앱 전달값으로)
- 관리자: Firebase 커스텀 클레임 `role` (`admin` / `curator` 등). `/admin/**`는 클레임 + 메뉴 권한 문서로 이중 검사
- 오류: 토큰 없음·잘못됨 401, 권한 없음 403, 인증 서비스 장애 503

## 4. API 개요 (0~2단계) [제안]

| 메서드·경로 | 설명 | 단계 |
|---|---|---|
| `POST /auth/kakao` | 카카오 → 커스텀 토큰 | 0 |
| `GET·PUT /users/me` | 내 정보 조회·생성/수정 (닉네임, 프로필 이미지, 기본 테마) | 0 |
| `DELETE /users/me` | 탈퇴 (데이터·파일 삭제, 스토어 필수) | 0 |
| `POST /users/me/consents` | 약관·개인정보 동의 이력 | 0 |
| `POST /devices` | FCM 토큰 등록 | 0 |
| `GET /app/config` | 최소 앱 버전·공지·기능 스위치 (426 `upgrade_required` 판단) | 0 |
| `POST /uploads` | 업로드용 서명 URL 발급 (용도·용량·형식 검사, 임시 경로) | 1 |
| `GET·POST·PATCH·DELETE /houses` | 친구 집 | 1 |
| `GET·POST·PATCH·DELETE /characters` | 친구, 목록이 곧 호감도 순위 (`rank` 포함) | 1 |
| `GET·POST·DELETE /characters/{id}/photos` | 앨범 (업로드 확정 = 임시→정식 경로 이동 + 호감도) | 1 |
| `GET /photos/recent` | 홈 최근 사진 | 1 |
| `GET /frame-templates` · `GET /themes` | 관리자가 올린 틀·테마 목록 | 2 |
| `GET·POST·PATCH·DELETE /frames` | 사용자 프레임 | 2 |
| `POST /photos/{id}/caption-suggestions` | Gemini 한 줄 문장 후보 3개 (AI 횟수 차감) | 2 |
| `PUT /photos/{id}/caption` | 문장 확정 → 포켓북 수록 | 2 |
| `POST /photocards/ocr` | 올린 컷 말풍선 읽기 (AI 횟수 차감) | 2 |
| `POST /photocards` | 포토카드 생성 → 포켓북 수록 | 2 |
| `GET /characters/{id}/pocketbook?cursor=` | 포켓북 쪽 단위 (4장씩) | 2 |
| `GET /ai/usage` | 남은 AI 횟수 | 2 |
| `POST /frames/background` | (선택) AI 배경 생성 | 2 |

- 목록은 커서 페이지네이션, 응답 이미지 URL은 짧은 서명 URL (예: 15분)
- 응답·오류 형식은 기억의 캡슐과 같게: `{ "error": { "code": "...", "message": "한국어" } }`

## 5. 파일 업로드 흐름 [제안]

```mermaid
sequenceDiagram
    participant A as 앱
    participant S as 서버
    participant G as Cloud Storage
    A->>S: POST /uploads {purpose, contentType, size}
    S-->>A: {uploadId, signedPutUrl, expiresIn}
    A->>G: PUT 파일 (서명 URL)
    A->>S: POST /characters/{id}/photos {uploadId, source}
    S->>G: 임시 경로 확인 → 정식 경로로 이동
    S->>S: 소유권 확인, 문서 저장, 호감도 +n (한 트랜잭션)
    S-->>A: 사진 정보 + 조회용 서명 URL
```

- 확정되지 않은 임시 파일은 버킷 수명 주기 규칙(`server/storage-lifecycle.json`)이 하루 뒤 삭제
- 섬네일: 앱이 올릴 때 작은 사본을 함께 올림 (서버 이미지 처리 없음) [제안]

## 6. AI 처리 [확정: Gemini·안전 필터·횟수 제한 / 제안: 세부]

| 기능 | 모델 용도 | 호출 위치 | 횟수 키 |
|---|---|---|---|
| 한 줄 문장 (F-17) | 멀티모달 → 글 | 동기 API (응답 10초 내) | `caption` |
| 말풍선 읽기 (F-18) | 멀티모달 OCR | 동기 API | `ocr` |
| 캐릭터 말투 대사 (F-18) | 글 생성 | 동기 API | `caption` |
| 배경 생성 (F-06 선택) | 이미지 생성 | 동기 API (30초 내) | `background` |
| 4컷 만화 (F-10) | 스토리보드·이미지·검수 | **비동기 작업** (4단계) | `comic` |

- 안전 필터 기본값 유지. 프롬프트에 실존 인물·유명 캐릭터 이름 금지, 캐릭터 이름은 사용자가 등록한 값만
- 횟수 제한: 요금제 규칙(일·주·월·평생)을 트랜잭션으로 예약 → 성공 시 확정, 실패 시 되돌림. 한도는 관리자 `plans` 에서 조정 → [AI-QUOTA.md](./AI-QUOTA.md)
- 사진은 서버가 Storage에서 바로 읽어 Gemini에 전달 (앱이 원본을 서버로 다시 보내지 않음)
- 4단계 비동기 작업: `jobs/{id}` 등록 → Cloud Tasks가 `/internal/jobs/run` 호출(OIDC 서비스 계정 인증, 기억의 캡슐 내부 drain 방식) → 진행률 저장 → 완료 시 `push_outbox` → FCM. 앱은 `GET /jobs/{id}` 폴링 + 푸시

## 7. Cloud Functions (Node 22) [제안]

| 함수 | 트리거 | 하는 일 |
|---|---|---|
| `deliverPush` | `push_outbox/{id}` 생성 | FCM 발송, 실패 토큰 정리 |
| `retryOutboxes` | 5분마다 | 미발송 푸시 재시도 |
| `cleanupDeletedUsers` | 매일 | 탈퇴 사용자 파일·문서 남은 것 삭제 |

## 8. 배포·환경 [제안]

- 프로필: `local`(에뮬레이터) / `dev` / `prod`. 기본 `prod`, 잘못된 조합이면 기동 실패
- GitHub Actions: PR → 테스트 / `develop` push → 이미지 빌드 → dev Cloud Run 배포 (Workload Identity, 키 파일 없음)
- Cloud Run 공개 호출 + 업무 API는 Firebase 인증 필수. 서비스 계정 최소 권한 (Firestore 사용자, Storage 객체 관리자, Secret 접근자)
- Secret Manager → 런타임 환경변수 `GEMINI_API_KEY`, `KAKAO_REST_KEY`, `META_APP_SECRET`
- 로그에 토큰·사진 URL·캡션 원문을 남기지 않음
