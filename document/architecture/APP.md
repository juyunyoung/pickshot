# 픽샷 앱 아키텍처 (Capacitor)

- 문서 버전: v0.1 (초안) · 작성일: 2026-12-16
- 참고: 히바 `heeva2.0/app` 구조 (코드는 복사하지 않음). 서버 연동 방식만 기억의 캡슐식(API + Firebase 토큰)으로 바꿈

## 1. 기술 스택 [확정: Capacitor 한 벌 / 제안: 세부]

| 영역 | 기술 |
|---|---|
| 프레임워크 | TanStack Start (SPA 모드) + React 19 + Vite |
| UI | Tailwind v4 + shadcn/Radix |
| 서버 상태 | TanStack Query (React Query) |
| 네이티브 | Capacitor 8 (iOS·Android) — `appId: com.daljoalab.pickshot` |
| 로그인 | `@capacitor-firebase/authentication` (구글·애플·페이스북 네이티브) + Firebase JS SDK, 카카오 SDK 플러그인 |
| 푸시 | `@capacitor-firebase/messaging` (FCM) |
| 카메라 | 카메라 미리보기 플러그인 (웹뷰 뒤에 카메라, 앞에 프레임 겹치기) |
| 사진 선택 | 웹 파일 선택(`<input type="file">`) — 두 OS 모두 기본 사진 선택 화면이 열림 |
| 오늘 사진 (iOS) | `@capacitor-community/media` 또는 자체 PhotoKit 플러그인 (4단계) |
| 누끼 | 자체 플러그인: iOS Vision 피사체 분리 / Android ML Kit Subject Segmentation [확정 A1] |
| 파일·공유 | `@capacitor/filesystem`, `@capacitor/share` |
| OTA | 히바 방식 `src/lib/ota/*` (웹 번들 교체) |

## 2. 폴더 구조 [제안]

```
app/
├─ capacitor.config.ts
├─ android/  ios/                 cap sync 결과 (네이티브 설정·자체 플러그인)
├─ src/
│  ├─ routes/                     파일 기반 라우트
│  │  ├─ __root.tsx
│  │  ├─ _tabs.tsx                하단 탭 레이아웃
│  │  ├─ _tabs.home.tsx           홈 요약 (상단 버튼)
│  │  ├─ _tabs.my.tsx             나의 계정 (상단 버튼)
│  │  ├─ _tabs.shoot.tsx          찍기
│  │  ├─ _tabs.keep.tsx           보관하기 (앨범·포켓북)
│  │  ├─ _tabs.record.tsx         기록하기
│  │  ├─ _tabs.collect.tsx        모으기
│  │  ├─ _tabs.house.*  _tabs.character.*   작품·캐릭터 등록·상세·수정, 앨범
│  │  ├─ auth.*.tsx               로그인·이메일 가입·약관
│  │  ├─ frame.new.tsx  frame.$id.shoot.tsx
│  │  ├─ caption.$photoId.tsx  photocard.new.tsx
│  │  └─ pocketbook.$characterId.tsx
│  ├─ services/                   *.service.ts — 서버 API 호출만 (히바의 Supabase 호출 자리)
│  ├─ lib/
│  │  ├─ api/client.ts            fetch 래퍼: ID 토큰 첨부, 401 시 토큰 갱신 1회, 오류 한국어 변환
│  │  ├─ api/types.gen.ts         서버 OpenAPI에서 생성한 타입
│  │  ├─ firebase.ts              Firebase 초기화 (공개 설정값)
│  │  ├─ auth-context.tsx
│  │  ├─ upload.ts                POST /uploads → 서명 URL PUT → 확정
│  │  ├─ native/                  자체 플러그인 래퍼 (누끼, 오늘 사진)
│  │  └─ ota/
│  ├─ components/  hooks/  types/  utils/
│  └─ assets/
└─ .env.local                     VITE_API_BASE_URL, VITE_FIREBASE_* (공개 값만, 커밋 금지)
```

- 히바의 `createServerFn`·`server.ts` 는 쓰지 않는다. 비밀 키가 필요한 일은 전부 `server/` API로
- 서버 주소 전환은 기억의 캡슐 `MC_BACKEND` 처럼 `.env.local` 한 줄로 (`local` 에뮬레이터 / `dev`)
- 서버 없이 화면 작업할 수 있게 `services/mock/` 모의 응답 [제안] (기억의 캡슐 `MockAPIClient` 방식)

## 3. 공통 규칙

- 서버 호출은 모두 `Authorization: Bearer <Firebase ID token>`. Firestore·Storage SDK 직접 사용 금지 (파일만 서명 URL)
- 이미지 표시는 서버가 준 서명 URL. 만료되면 목록을 다시 받아 갱신 (React Query `staleTime` < URL 수명)
- 기기에 남기는 것: 로그인 상태(Firebase), FCM 토큰, 최근 테마 설정, 이미지 캐시. 사진 원본은 사용자가 '기기 저장'을 누를 때만
- 네트워크 오류 문구 통일, 기술 메시지 노출 금지
- 서버가 426 `upgrade_required` 를 주면 스토어 업데이트 안내

## 4. 기능별 구현 (0~2단계)

| 기능 | 앱에서 하는 일 | 서버 |
|---|---|---|
| 로그인 (F-01) | 네이티브 로그인 → Firebase 로그인 → `PUT /users/me` | 회원 문서 생성 |
| 프로필 (F-02) | 닉네임·이미지 업로드 | `PUT /users/me` |
| 친구 집·친구 (F-03·04) | 목록·등록·수정, 순위 표시 | CRUD, 호감도 계산 |
| 앨범 (F-05) | 사진 선택 → 업로드 → 확정 | 경로 이동·호감도 |
| 프레임 만들기 (F-06) | 사진 → 누끼(기기) → 틀 선택 → 배치·회전·문구 편집(캔버스) → PNG 레이어 업로드 | 프레임 문서 저장, (선택) 배경 생성 |
| 프레임 촬영 (F-07) | 카메라 미리보기 위에 프레임 오버레이 → 1컷/네컷 연속 촬영 → **기기에서 캔버스 합성** → 업로드 | 앨범 등록 (`source: frame_shot`) |
| 포켓북 (F-17) | 사진 후 '한 줄 문장 넣기' → 테마 선택 → 후보 3개 → 확정. 액자 벽·4칸 포켓 화면 | Gemini 후보, 캡션 저장 |
| 포토카드 (F-18) | 만화 컷 업로드 → 대사(입력 / 말풍선 읽기 / AI) → 55×85 카드 합성(기기) → 업로드 | OCR·대사 생성, 저장 |
| 공유 | 공유 시트 (F-16 직접 게시는 5단계) | — |

- 합성은 기기에서 (Canvas/OffscreenCanvas). 서버 이미지 처리 없음 → 비용·지연 감소 [제안]
- 테마 액자·벽·포토카드 디자인 이미지는 관리자가 올린 콘텐츠(`/themes`, `/frame-templates`)를 받아 씀

## 5. 4단계 이후 자리 (참고)

- 4컷 일기: iOS 오늘 사진 자동 선별(PhotoKit, 찍은 날짜 기준) / Android Photo Picker (`READ_MEDIA_IMAGES` 안 씀) [확정]
- 작업 진행률: `POST /diaries` → `jobId` → `GET /jobs/{id}` 폴링 + 완료 푸시. 앱을 껐다 켜도 `jobs`에서 복원

## 6. 빌드·배포

- `npm run build:ios|android` = `vite build` → `cap sync` (히바와 동일)
- 스토어 빌드는 로컬 Xcode / Android Studio. 테스트 배포: TestFlight, 내부 테스트 트랙
- OTA: `scripts/publish-ota.ts` → 웹 번들 zip을 관리자 '앱 업데이트' 메뉴로 등록 (네이티브 변경은 스토어 배포)
