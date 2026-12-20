import type { CapacitorConfig } from '@capacitor/cli'

const config: CapacitorConfig = {
  appId: 'com.daljoalab.pickshot',
  appName: '픽샷',
  webDir: 'dist/client',
  plugins: {
    FirebaseAuthentication: {
      // 네이티브에서 자격 증명만 받고, 로그인은 Firebase JS SDK에서 한다 (토큰을 JS 쪽에서 쓰기 위해)
      skipNativeAuth: true,
      providers: ['google.com', 'apple.com', 'facebook.com'],
    },
  },
}

export default config
