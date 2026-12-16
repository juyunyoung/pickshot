# 픽샷 (PickShot)

"내 픽(Pick)과 찍은 샷" — 달조아랩 모바일 앱

- 패키지명: `com.daljoalab.pickshot` (Android applicationId / iOS Bundle ID 공통)
- 저장소: https://github.com/juyunyoung/pickshot

## 폴더 구성
- `document/` — 기획 문서 ([PRD](document/PRD.md), [아키텍처](document/architecture/README.md))
- `server/` — API 서버 (Spring Boot, Cloud Run, Firebase) — [server/README.md](server/README.md)
- `app/` — 모바일 앱 (Capacitor, 안드로이드·iOS 한 벌)
- `admin/` — 관리자 웹 — 2단계에 생성

> `.env` 등 비밀 값은 절대 커밋하지 않는다.
