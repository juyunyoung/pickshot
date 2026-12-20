# 픽샷 (PickShot)

## 프로젝트 개요
- 달조아랩의 두 번째 포트폴리오 앱 (AI 이미지 기능 중심, 덕질 앱 데모·영업 자산)
- 한 줄 정의: 내 최애와 함께 사는 집 — 최애 작품(집)·캐릭터(친구) 모으기, 캐릭터 프레임 촬영, AI 4컷 만화 일기
- 기존 `cartoonDiary`·`cartoonhouse`의 좋은 기능만 모아 새로 만든다. **기존 코드는 복사하지 않고 흐름만 참고**

## 문서 (먼저 읽기)
- `document/PRD.md` — 기능·화면·데이터·개발 단계·결정 현황
- `document/architecture/` — 백엔드·앱·DB·관리자 아키텍처
- `document/AUTH-SNS.md` — 로그인(합집합·교집합), SNS 게시 설계
- `document/ENV-SETUP.md` — 키 발급·`.env.local` 세팅
- `document/CARTOONHOUSE-APP-START.md` — 원래 기획·기존 앱 분석
- `document/sessions/` — 세션별 진행 기록 (최신 파일부터 읽기)

## 확정 사항
- 앱 이름: 픽샷 (PickShot) / 패키지명: `com.daljoalab.pickshot`
- 저장소: github.com/juyunyoung/pickshot (비공개), 커밋 이메일 `yunyoung.ju@gmail.com` (저장소 로컬 설정)
- 구성: `app/`(TanStack Start + React 19 + Capacitor 8, 히바 구조) · `admin/`(Next.js, 콘텐츠 업로드) · `server/`(Java 21 Spring Boot, Cloud Run, 기억의 캡슐 구조) — Firebase 인증·Firestore·Cloud Storage·FCM. Supabase 안 씀
- AI: Gemini (새 키 발급)
- 아키텍처 세부: 누끼는 기기 안(자체 플러그인), 관리자 콘텐츠 메뉴는 2단계, 콘텐츠 버킷 공개 읽기, OTA 히바 방식, `pickshot-dev` 환경부터
- 시작 범위: 0~2단계 (기반 → 친구 집 → 프레임)
- 캐릭터 포켓북(F-17): 2단계 포함, 사진에 테마 말투 AI 한 줄 문장 → 캐릭터별 포켓북 자동 수록, 벽·문장 테마 5종(유럽풍·개그·동양식·소박·만화)
- 최애 포토카드(F-18): 2단계 포함, 사용자가 올린 만화 컷 + 대사(직접 입력·말풍선 읽기·AI 캐릭터 말투) → 포켓북 수록, 원작 대사 자동 검색 안 함
- 메뉴: 하단 탭 찍기·보관하기·기록하기·모으기, 상단 홈·나의 계정 버튼
- 4컷 만화 일기: 하단 탭 '기록하기'. 사진 입력은 iOS 오늘 사진 자동 선별 / Android 사진 선택 화면(사진첩 전체 읽기 권한 안 씀)
- 내 아바타(F-09): 프로필 만들 때 선택 단계(건너뛰기 가능), 나중에 마이에서도 생성
- 키: 서버 비밀 키는 Secret Manager, 앱·관리자는 공개 설정값만 `.env.local` (커밋 금지). 소셜 로그인은 Firebase 콘솔 > Authentication (카카오는 서버 커스텀 토큰)
- 로그인: 구글·애플·카카오·페이스북 + 이메일 가입. SNS 게시: 인스타그램·페이스북·쓰레드 (로그인과 별개 연결)

## 꼭 지킬 것
- `.env`·`.env.local`·키 절대 커밋 금지, 키를 채팅에 붙이지 않음
- 앱·관리자는 Firestore·Storage 직접 접근 금지(규칙 전부 차단), 서버가 Firebase UID로 소유권 검사. 사용자 Storage 비공개 + 서명 URL
- AI 안전 필터 기본값 유지, 사용자별 AI 일일 횟수 제한
- 캐릭터 이미지는 사용자가 올린 것만 (공식 이미지 제공·유명 캐릭터 생성 금지)

## 작업 규칙
- 답변은 간결하게, 반존대 말투
- 큰 작업(대량 코드 생성 등)은 시작 전에 확인받기
- 세션 종료 시 결정사항·진행상황·다음 할 일을 `document/sessions/YYYY-MM-DD.md`로 정리
- 확정된 내용은 이 파일의 "확정 사항"과 PRD 결정 현황에 반영
