# pickshot-server

픽샷 API 서버. Java 21 · Spring Boot 4 · Firebase Admin SDK · Cloud Run. 설계는 [document/architecture/BACKEND.md](../document/architecture/BACKEND.md).

## 0단계 API

| 경로 | 인증 | 설명 |
|---|---|---|
| `GET /actuator/health` | 없음 | 상태 확인 |
| `GET /app/config?platform=ios&version=1.0.0` | 없음 | 최소 버전(`upgradeRequired`)·공지·기능 스위치 |
| `POST /auth/kakao` | 없음 | 카카오 access token → Firebase 커스텀 토큰 |
| `GET·PUT·DELETE /users/me` | ID 토큰 | 내 정보 조회·생성/수정·탈퇴 |
| `POST /users/me/consents` | ID 토큰 | 약관·개인정보 동의 이력 |
| `POST /devices` | ID 토큰 | FCM 토큰 등록 |

- 인증: `Authorization: Bearer <Firebase ID token>`
- 오류: `{ "error": { "code": "...", "message": "한국어" } }` (401 토큰 없음·만료, 403 권한, 503 인증 서비스 장애)
- API 문서: local·dev 에서 `/swagger-ui.html`, `/v3/api-docs`

## 실행

```bash
# 테스트
./gradlew test

# 로컬 (Firebase 에뮬레이터 사용, 키 필요 없음)
firebase emulators:start --project demo-pickshot      # server/ 폴더에서
FIREBASE_AUTH_EMULATOR_HOST=127.0.0.1:9099 FIRESTORE_EMULATOR_HOST=127.0.0.1:8085 \
  ./gradlew bootRun --args='--spring.profiles.active=local'
```

## 프로필·환경변수

| 프로필 | 용도 |
|---|---|
| `local` | 에뮬레이터, 카카오 앱 ID 검사 생략, API 문서 열림 |
| `dev` | `pickshot-dev` 프로젝트 (Cloud Run) |
| `prod` (기본) | 운영. API 문서 닫힘 |

| 환경변수 | 설명 |
|---|---|
| `FIREBASE_PROJECT_ID` | GCP/Firebase 프로젝트 ID |
| `USER_BUCKET` | 사용자 파일 버킷 (비공개) |
| `KAKAO_APP_ID` | 카카오 앱 ID (숫자). local 외에는 필수 |
| `ADMIN_ORIGIN` | 관리자 웹 주소 (CORS) |

Cloud Run에서는 서비스 계정 기본 자격 증명을 쓰므로 키 파일이 필요 없다. 비밀 값(Gemini 등, 2단계~)은 Secret Manager → 환경변수.

## 배포 (dev)

```bash
gcloud run deploy pickshot-server --source . --region asia-northeast3 \
  --project pickshot-dev --allow-unauthenticated \
  --set-env-vars SPRING_PROFILES_ACTIVE=dev,KAKAO_APP_ID=<카카오 앱 ID>
firebase deploy --only firestore:rules,firestore:indexes,storage --project pickshot-dev
```

`--allow-unauthenticated` 는 Cloud Run 입구만 연다는 뜻이고, 업무 API는 Firebase ID 토큰이 없으면 401.
