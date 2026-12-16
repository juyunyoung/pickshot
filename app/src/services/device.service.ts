import { App } from '@capacitor/app'
import { Capacitor } from '@capacitor/core'
import { FirebaseMessaging } from '@capacitor-firebase/messaging'
import { api } from '~/lib/api/client'
import { isMock } from '~/lib/config'

export const deviceService = {
  /** 네이티브 앱에서만: 알림 권한 → FCM 토큰 → 서버 등록. 실패해도 앱 사용은 계속. */
  async registerPush(): Promise<void> {
    if (isMock || !Capacitor.isNativePlatform()) return
    const perm = await FirebaseMessaging.requestPermissions()
    if (perm.receive !== 'granted') return
    const { token } = await FirebaseMessaging.getToken()
    const info = await App.getInfo()
    await api<void>('/devices', {
      method: 'POST',
      body: { platform: Capacitor.getPlatform(), fcmToken: token, appVersion: info.version },
    })
  },
}
