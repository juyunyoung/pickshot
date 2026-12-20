# 픽샷 아키텍처 개요

- 문서 버전: v0.1 (초안) · 작성일: 2026-12-16
- 기준: [PRD v0.4](../PRD.md) 0~2단계 범위 (+ 3~5단계 자리만 잡아 둠)
- 참고 구조 (읽기만, 코드 복사 안 함)
  - **서버·DB**: 기억의 캡슐 `memory-capsule-cloud` — Spring Boot 모듈형 모놀리스 + Cloud Run + Firebase
  - **앱·관리자**: 히바 `heeva2.0` — `app/`(TanStack Start + Capacitor) · `admin/`(Next.js, 역할별 메뉴 권한, 콘텐츠 업로드)

> 표시: **[확정]** 사용자 확인 / **[제안]** 이 문서에서 처음 제안 / **[미정]** 결정 필요

## 1. 한눈에 보기 [확정: 구성 / 제안: 세부]

```mermaid
flowchart TD
    app["app/ — Capacitor 앱 (iOS·Android 한 벌)<br/>TanStack Start SPA + React 19"]
    admin["admin/ — 관리자 웹 (Next.js)<br/>콘텐츠 업로드·회원·신고·앱 업데이트"]
    fauth["Firebase Authentication<br/>구글·애플·페이스북·이메일 (+카카오 커스텀 토큰)"]

    subgraph gcp["GCP 프로젝트 (서울 asia-northeast3)"]
        server["server/ — Spring Boot (Java 21)<br/>Cloud Run 모듈형 모놀리스"]
        fs[("Firestore")]
        gcs[("Cloud Storage<br/>사용자 버킷(비공개) · 콘텐츠 버킷")]
        fn["functions/ — Cloud Functions (Node 22)<br/>푸시·예약 정리"]
        sm["Secret Manager<br/>Gemini 키·카카오·메타 키"]
    end

    gemini["Gemini API"]
    fcm["FCM"]

    app -->|"로그인"| fauth
    admin -->|"로그인 (관리자 역할 클레임)"| fauth
    app -->|"HTTPS + Firebase ID 토큰"| server
    admin -->|"HTTPS + Firebase ID 토큰 (/admin/**)"| server
    app -->|"서명 URL로 업로드·조회"| gcs
    admin -->|"서명 URL로 콘텐츠 업로드"| gcs
    server --> fs
    server -->|"서명 URL 발급"| gcs
    server --> gemini
    sm -.-> server
    fs -->|"push_outbox 트리거"| fn
    fn --> fcm --> app
```

**핵심 규칙**
1. 앱·관리자는 **Firestore·Storage에 직접 읽기/쓰기하지 않는다.** 모든 데이터는 서버 API를 거친다. (기억의 캡슐과 동일: Firestore·Storage 보안 규칙 전부 차단, 서버는 Admin SDK 사용)
2. 파일(사진·프레임·콘텐츠)만 서버가 발급한 **서명 URL**로 Cloud Storage에 직접 올리고 받는다.
3. 소유권 검사는 서버 서비스 계층에서 Firebase UID로 한다. (Supabase RLS 역할을 서버가 대신)
4. AI 키는 서버에만 (Secret Manager). 앱·관리자는 Gemini를 직접 부르지 않는다.
5. 사용자별 AI 일일 횟수 제한은 서버가 트랜잭션으로 검사·차감한다.

## 2. 저장소 구성 [제안]

히바처럼 한 저장소(`juyunyoung/pickshot`)에 폴더로 나눈다.

```
pickshot/
├─ app/         Capacitor 앱 (히바 app/ 구조)
├─ admin/       관리자 웹 (히바 admin/ 구조)
├─ server/      Spring Boot API (기억의 캡슐 cloud 구조)
│  ├─ functions/          Cloud Functions (Node)
│  ├─ firestore.rules     전부 차단
│  ├─ storage.rules       전부 차단
│  └─ firestore.indexes.json
└─ document/    PRD·아키텍처·세션 기록
```

## 3. 세부 문서

| 문서 | 내용 |
|---|---|
| [BACKEND.md](./BACKEND.md) | 서버 모듈·API·인증·AI·파일 업로드·배포 |
| [APP.md](./APP.md) | Capacitor 앱 구조·플러그인·화면별 구현 |
| [DB.md](./DB.md) | Firestore 컬렉션·Storage 경로·인덱스 |
| [AI-QUOTA.md](./AI-QUOTA.md) | AI 사용 횟수·요금제(일·주·월·평생 한도, 충전권, 차감 흐름) |
| [ADMIN.md](./ADMIN.md) | 관리자 웹·콘텐츠 업로드·권한 |

## 4. PRD에서 바뀌는 것

| PRD 기존 (7장) | 바뀐 구조 |
|---|---|
| Supabase Auth | Firebase Authentication (카카오는 서버가 커스텀 토큰 발급) |
| Postgres + RLS | Firestore + 서버 소유권 검사 (규칙은 전부 차단) |
| Supabase Storage | Cloud Storage + 서버 서명 URL |
| Edge Functions / `createServerFn` | Spring Boot API (Cloud Run) |
| Realtime으로 작업 진행률 | `jobs` 문서 + 앱 폴링 + 완료 시 FCM 푸시 (4단계) |
| pgvector | Firestore 벡터 검색 (5단계) |
| `.env.local`에 키 | 서버 키는 Secret Manager, 앱·관리자는 공개 설정값만 `.env.local` |

## 5. 세부 결정 [확정 2026-12-16]

| # | 항목 | 결정 |
|---|---|---|
| A1 | AI 배경 지우기(누끼) 위치 | **기기 안** — iOS Vision 피사체 분리 / Android ML Kit Subject Segmentation, 자체 Capacitor 플러그인. 무료·빠름·사진이 서버로 안 감 |
| A2 | 카카오 로그인 방식 | **서버 커스텀 토큰** (`POST /auth/kakao`) — Identity Platform 유료 전환 불필요. 카카오만 쓰는 게 아니라 구글·애플·페이스북·이메일(Firebase 기본 제공자)과 함께 씀. iOS는 소셜 로그인이 있으므로 **애플 로그인 필수** |
| A3 | 관리자 웹 시기 | **2단계에 콘텐츠 메뉴만 먼저** (프레임 틀·테마·스티커·AI 한도·권한). 회원·신고·사용량·앱 업데이트는 5단계 |
| A4 | 콘텐츠 버킷 | 관리자 콘텐츠는 **공개 읽기 버킷**(나중에 CDN). 사용자 버킷은 비공개 + 서명 URL 유지 |
| A5 | OTA(F-14) | **히바 방식 유지** (웹 번들 zip + `app_releases`), 저장 위치만 Cloud Storage 콘텐츠 버킷 |
| A6 | 환경 | **`pickshot-dev` 하나로 시작**, 출시 전 `pickshot-prod` 분리 |
