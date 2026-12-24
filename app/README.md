# pickshot-app

픽샷 모바일 앱. TanStack Start(SPA) + React 19 + Tailwind v4 + Capacitor 8 (iOS·Android 한 벌). 설계는 [document/architecture/APP.md](../document/architecture/APP.md).

## 바로 보기 (키 없이)

```bash
npm install
npm run dev:mock      # http://localhost:3000 — 가짜 로그인·가짜 서버
```

## 실제 서버·Firebase로

```bash
cp .env.example .env.local   # 값 채우기: document/ENV-SETUP.md
npm run dev
```

## 화면 (0~1단계)

| 경로 | 화면 |
|---|---|
| `/auth/login` | 카카오(준비 중)·구글·Apple(안드로이드 숨김)·페이스북·이메일 |
| `/auth/email` | 이메일 로그인·가입(인증 메일)·비밀번호 찾기 |
| `/auth/terms` | 만 14세·이용약관·개인정보(필수), 혜택 알림(선택) → `POST /users/me/consents` |
| `/auth/profile` | 닉네임 + 기본 테마 5종 → `PUT /users/me` |
| `/home` `/my` | 상단 버튼. 홈: 최애·친구 순위·최근 사진 / 나의 계정: 정보·로그아웃·탈퇴 |
| `/shoot` `/keep` `/record` `/collect` | 하단 탭. 찍기·기록하기·포켓북은 준비 중 |
| `/house/*` `/character/*` | 작품·캐릭터 등록·상세·수정, 캐릭터 앨범 |

- 시작 때 `GET /app/config` 로 최소 버전 확인 → 낮으면 업데이트 안내
- 네이티브 앱은 프로필 완성 후 알림 권한 → FCM 토큰 `POST /devices`

## 구조

```
src/
├─ routes/        파일 기반 라우트 (routeTree.gen.ts 는 자동 생성)
├─ services/      서버 API 호출 (*.service.ts), mock/ 가짜 서버
├─ lib/api/       fetch 래퍼(ID 토큰, 401 재시도 1회, 한국어 오류)
├─ lib/auth/      로그인 어댑터: Firebase(네이티브 플러그인 + JS SDK) / mock
└─ components/
```

## 명령

| 명령 | 설명 |
|---|---|
| `npm test` | 단위 테스트 (vitest) |
| `npm run typecheck` | 타입 검사 |
| `npm run build:ios` / `build:android` | 웹 빌드 → `cap sync` → Xcode / Android Studio에서 실행 |
