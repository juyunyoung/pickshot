# 픽샷 관리자 웹

- 문서 버전: v0.1 (초안) · 작성일: 2026-12-16
- 참고: 히바 `heeva2.0/admin` (Next.js, `(auth)`/`(protected)` 라우트, `services/*.service.ts`, 역할별 메뉴 권한)
- 바뀌는 점: 히바는 관리자가 Supabase에 직접 쓰지만, 픽샷은 **서버 `/admin/**` API**를 부른다 (Firestore 직접 접근 금지 원칙)

## 1. 구성 [제안]

| 영역 | 기술 |
|---|---|
| 프레임워크 | Next.js (App Router) + Tailwind + shadcn/ui + React Query + react-hook-form/zod |
| 로그인 | Firebase Auth (이메일). 커스텀 클레임 `role` 이 있는 계정만 |
| 데이터 | `server/` 의 `/admin/**` API (Bearer ID 토큰) |
| 파일 | `POST /admin/uploads` → 콘텐츠 버킷 서명 URL로 직접 업로드 → 등록 API |
| 배포 | Docker → Cloud Run (히바 `cloudbuild.yaml` 방식) |

```
admin/src/
├─ app/(auth)/login/
├─ app/(protected)/          대시보드 + 메뉴별 페이지
├─ services/*.service.ts     /admin API 호출
├─ lib/firebase.ts  lib/api.ts  lib/menu-config.ts
└─ middleware.ts             로그인·메뉴 권한 확인 (최종 검사는 서버)
```

## 2. 메뉴 (콘텐츠 업로드 중심)

| 메뉴 | 내용 | 단계 |
|---|---|---|
| 프레임 틀 | 틀 이미지 업로드, 슬롯 좌표, 순서·노출 | **2** |
| 테마 | 5종 액자·벽·포토카드 디자인 이미지, 말투 프롬프트 | **2** |
| 스티커 | 꾸미기 스티커 묶음 | 2 [제안] |
| 배너·공지 | 홈 배너, 공지사항 | 2~5 |
| AI 요금제 | 요금제별·기능별 규칙(일·주·월·평생 한도), 전체 상한 → [AI-QUOTA.md](./AI-QUOTA.md) | 2 |
| 회원 | 조회·정지 | 5 |
| 신고 | 처리 | 5 |
| AI 사용량 | 일별 사용 집계 | 5 |
| 앱 업데이트 | 최소 버전, OTA 번들 | 5 |
| 권한 | 역할별 메뉴 권한 (`admin` 은 전체 고정) | 2 |

> 2단계에는 콘텐츠 메뉴(프레임 틀·테마·스티커·AI 한도·권한)만 먼저 만든다 [확정 A3]

## 3. 원칙

- 관리자 콘텐츠는 **운영자가 만든 디자인 자산**만. 공식 캐릭터 이미지는 올리지 않음 (PRD 8.2)
- 사용자 사진은 관리자 화면에서 기본으로 보지 않음. 신고 처리 때만 해당 건의 서명 URL 표시 [제안]
- 모든 변경은 `admin_audit_logs` 에 누가·언제·무엇을 기록 [제안]
