import { useEffect, useState, type ReactNode } from 'react'
import { App } from '@capacitor/app'
import { Capacitor } from '@capacitor/core'
import type { AppConfig } from '~/lib/api/types'
import { appConfigService } from '~/services/app-config.service'

/** 앱 시작 때 최소 버전 확인. 서버가 업데이트 필요라고 하면 화면을 막는다. 확인 실패는 통과. */
export function AppGate({ children }: { children: ReactNode }) {
  const [cfg, setCfg] = useState<AppConfig | null>(null)

  useEffect(() => {
    let alive = true
    ;(async () => {
      const platform = Capacitor.getPlatform()
      const version = Capacitor.isNativePlatform() ? (await App.getInfo()).version : undefined
      const c = await appConfigService.get(platform, version)
      if (alive) setCfg(c)
    })().catch(() => undefined)
    return () => {
      alive = false
    }
  }, [])

  if (cfg?.upgradeRequired) {
    return (
      <div className="flex min-h-dvh flex-col items-center justify-center gap-3 p-8 text-center">
        <p className="text-4xl">📦</p>
        <h1 className="text-lg font-bold">새 버전이 나왔어요</h1>
        <p className="text-sm text-ink/70">스토어에서 픽샷을 업데이트해 주세요.</p>
      </div>
    )
  }
  return (
    <>
      {cfg?.notice && (
        <div className="safe-top bg-brand-100 px-4 py-2 text-center text-xs text-brand-600">{cfg.notice}</div>
      )}
      {children}
    </>
  )
}
