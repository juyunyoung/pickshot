# 키·환경 세팅 방법 (Firebase · Cloud Run)

- 2026-12-16 기술 구성 변경(Supabase → Firebase·Cloud Run)에 맞춰 새로 썼어요. 구조는 [architecture/README.md](./architecture/README.md).
- 키를 채팅·코드·문서에 붙여넣지 않는다. `.env.local`, `google-services.json`, `GoogleService-Info.plist`, 서비스 계정 키는 커밋 금지 (`.gitignore`에 걸려 있음)

## 0. 키 없이 먼저 보기

| 대상 | 방법 |
|---|---|
| 앱 화면 | `cd app && npm run dev:mock` (가짜 로그인·가짜 서버) |
| 서버 | Firebase 에뮬레이터 + `local` 프로필 → [server/README.md](../server/README.md) |

## 1. Firebase 프로젝트 (`pickshot-dev`)

1. https://console.firebase.google.com → 프로젝트 추가 → ID `pickshot-dev` (GCP 프로젝트도 같이 생김)
2. 결제 계정 연결 (Cloud Run·Secret Manager 사용, 무료 한도 안에서 시작)
3. **Firestore** → 데이터베이스 만들기 → 위치 `asia-northeast3 (서울)`, 프로덕션 모드
4. **Storage** → 시작하기 → 같은 위치. 버킷 이름을 서버 `USER_BUCKET` 에 넣는다
5. 규칙 배포: `cd server && firebase deploy --only firestore:rules,firestore:indexes,storage --project pickshot-dev` (전부 차단 규칙)

## 2. 로그인 제공자 (Firebase 콘솔 > Authentication > 로그인 방법)

| 제공자 | 할 일 |
|---|---|
| 이메일/비밀번호 | 사용 설정 |
| Google | 사용 설정. Android 앱의 SHA-1 지문 등록(프로젝트 설정 > 내 앱) |
| Apple | 사용 설정. Apple Developer에서 Sign in with Apple 켜기 (iOS 필수) |
| Facebook | developers.facebook.com 앱 ID·시크릿 입력. 앱의 `rgcfaIncludeFacebook = true` + 페이스북 앱 ID 리소스 추가 후 사용 |
| 카카오 | Firebase 제공자 아님. developers.kakao.com 앱 만들기 → **앱 ID(숫자)** 를 서버 `KAKAO_APP_ID` 에. 앱 쪽 카카오 SDK 연결은 다음 작업 |

[AUTH-SNS.md](./AUTH-SNS.md) 의 합집합·교집합 설명은 그대로 유효 (저장 위치만 Firestore `users`)

## 3. 앱 (`app/.env.local`)

```bash
cp app/.env.example app/.env.local
```

| 변수 | 어디서 | 비고 |
|---|---|---|
| `VITE_API_BASE_URL` | 로컬 `http://localhost:8080` / Cloud Run 주소 | |
| `VITE_FIREBASE_API_KEY` 등 5개 | Firebase 콘솔 > 프로젝트 설정 > 내 앱 > **웹 앱** 추가 > SDK 설정 | 공개 값 |
| `VITE_FIREBASE_AUTH_EMULATOR_URL` | 에뮬레이터 쓸 때만 `http://127.0.0.1:9099` | |

네이티브 설정 파일 (커밋 금지):
- Android: 내 앱 > Android 앱 추가(`com.daljoalab.pickshot`) → `google-services.json` 을 `app/android/app/` 에
- iOS: iOS 앱 추가(같은 번들 ID) → `GoogleService-Info.plist` 를 Xcode로 `App/App/` 에 추가, 구글 로그인용 `REVERSED_CLIENT_ID` 를 URL Types에 추가
- 그다음 `npm run build:android` / `build:ios`

> `VITE_` 값은 앱 코드에 그대로 들어간다. 비밀 키는 절대 `VITE_` 로 넣지 않는다.

## 4. 서버 (Cloud Run)

| 환경변수 | 값 |
|---|---|
| `SPRING_PROFILES_ACTIVE` | `dev` |
| `FIREBASE_PROJECT_ID` | `pickshot-dev` (dev 프로필 기본값) |
| `USER_BUCKET` | 사용자 버킷 |
| `KAKAO_APP_ID` | 카카오 앱 ID |
| `ADMIN_ORIGIN` | 관리자 웹 주소 (2단계) |

- 키 파일 없음: Cloud Run 서비스 계정 권한(Firestore 사용자, Storage 객체 관리자, Firebase 인증 관리자, Secret 접근자)으로 접근
- 비밀 값(2단계 Gemini, 5단계 메타 앱)은 **Secret Manager** → Cloud Run 환경변수로 연결
- 배포 명령은 [server/README.md](../server/README.md)

### 4-1. 사진 저장소 (1단계부터, 한 번만)

사진은 앱이 서버가 만든 임시 주소(서명 URL)로 버킷에 바로 올려요. 아래를 한 번 실행하면 돼요.
`<버킷>` 은 Firebase 콘솔 > Storage 위쪽에 보이는 이름(`gs://` 뺀 부분), `<서명 계정>` 은 콘솔 > 프로젝트 설정 > 서비스 계정에 보이는 `firebase-adminsdk-...@pickshot-dev.iam.gserviceaccount.com` 이에요.

```bash
cd server
# 앨범 조회용 인덱스 + 차단 규칙 (인덱스는 만들어지는 데 몇 분 걸려요)
firebase deploy --only firestore:rules,firestore:indexes,storage --project pickshot-dev

# 앱에서 바로 올릴 수 있게 허용 + 저장하지 않은 임시 파일은 하루 뒤 삭제
gcloud storage buckets update gs://<버킷> --cors-file=storage-cors.json --lifecycle-file=storage-lifecycle.json --project pickshot-dev

# 내 구글 계정이 서명 계정 이름으로 임시 주소를 만들 수 있게 허용
gcloud services enable iamcredentials.googleapis.com --project pickshot-dev
gcloud iam service-accounts add-iam-policy-binding <서명 계정> --project pickshot-dev \
  --member="user:<내 구글 이메일>" --role="roles/iam.serviceAccountTokenCreator"
```

그다음 서버를 켤 때 두 값을 더 넣어요.

```bash
USER_BUCKET=<버킷> STORAGE_SIGNER=<서명 계정> ADMIN_ORIGIN=http://localhost:3000 SPRING_PROFILES_ACTIVE=dev ./gradlew bootRun
```

- Cloud Run에서는 `STORAGE_SIGNER` 를 비워 두고, Cloud Run 서비스 계정에 **자기 자신에 대한** `roles/iam.serviceAccountTokenCreator` 를 준다

## 5. Gemini (2단계부터)

https://aistudio.google.com/apikey → 새 키 → Secret Manager `GEMINI_API_KEY`. 예전 cartoonhouse에 노출된 키는 삭제.
