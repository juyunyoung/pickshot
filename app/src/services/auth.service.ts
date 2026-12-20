import { api } from '~/lib/api/client'

export const authService = {
  /** 카카오 SDK로 받은 access token → 서버가 확인 후 Firebase 커스텀 토큰 발급 */
  exchangeKakaoToken(accessToken: string): Promise<{ customToken: string }> {
    return api('/auth/kakao', { method: 'POST', body: { accessToken }, auth: false })
  },
}
