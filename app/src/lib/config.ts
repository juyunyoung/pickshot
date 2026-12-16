// 앱 공개 설정값. app/.env.local 에서 읽는다 (VITE_ 접두사만 앱에 들어감).

const env = import.meta.env

export const config = {
  apiMode: env.VITE_API_MODE === 'mock' ? 'mock' : 'real',
  apiBaseUrl: (env.VITE_API_BASE_URL ?? 'http://localhost:8080').replace(/\/$/, ''),
  firebase: {
    apiKey: env.VITE_FIREBASE_API_KEY ?? '',
    authDomain: env.VITE_FIREBASE_AUTH_DOMAIN ?? '',
    projectId: env.VITE_FIREBASE_PROJECT_ID ?? '',
    appId: env.VITE_FIREBASE_APP_ID ?? '',
    messagingSenderId: env.VITE_FIREBASE_MESSAGING_SENDER_ID ?? '',
  },
  authEmulatorUrl: env.VITE_FIREBASE_AUTH_EMULATOR_URL || null,
} as const

export const isMock = config.apiMode === 'mock'
