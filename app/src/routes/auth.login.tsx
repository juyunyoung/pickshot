import { useState } from 'react'
import { Link, createFileRoute } from '@tanstack/react-router'
import { Capacitor } from '@capacitor/core'
import { Button, ErrorText, Screen } from '~/components/ui'
import { getAuthAdapter, type SocialProvider } from '~/lib/auth'
import { authErrorMessage, isCancelled } from '~/lib/auth/errors'
import { errorMessage } from '~/lib/api/errors'
import { isMock } from '~/lib/config'
import { useAfterSignIn } from '~/lib/use-after-sign-in'

export const Route = createFileRoute('/auth/login')({
  component: LoginScreen,
})

function LoginScreen() {
  const afterSignIn = useAfterSignIn()
  const [busy, setBusy] = useState<string | null>(null)
  const [error, setError] = useState<string | null>(null)
  // 애플 로그인은 iOS에서 필수, 안드로이드에서는 숨김
  const showApple = Capacitor.getPlatform() !== 'android'

  async function social(provider: SocialProvider) {
    setBusy(provider)
    setError(null)
    try {
      const profile = await getAuthAdapter().signInWithSocial(provider)
      await afterSignIn(profile)
    } catch (e) {
      if (!isCancelled(e)) setError(authErrorMessage(e) ?? errorMessage(e))
    } finally {
      setBusy(null)
    }
  }

  return (
    <Screen>
      <div className="flex flex-1 flex-col items-center justify-center gap-3 text-center">
        <div className="flex h-24 w-24 items-center justify-center rounded-[28px] bg-white text-5xl shadow-sm">📸</div>
        <h1 className="text-2xl font-extrabold tracking-tight">픽샷</h1>
        <p className="text-sm text-ink/60">내 최애와 함께 사는 집</p>
        {isMock && <p className="rounded-full bg-brand-100 px-3 py-1 text-xs text-brand-600">모의 모드 · 가짜 로그인</p>}
      </div>

      <div className="flex flex-col gap-2.5">
        <Button
          variant="custom"
          className=" bg-[#FEE500] text-[#191600] active:bg-[#f2d900]"
          disabled
          title="카카오 로그인은 카카오 앱 키 등록 후 열려요"
        >
          카카오로 시작하기 <span className="text-xs font-normal">(준비 중)</span>
        </Button>
        <Button variant="outline" disabled={!!busy} onClick={() => social('google')}>
          {busy === 'google' ? '로그인 중…' : '구글로 시작하기'}
        </Button>
        {showApple && (
          <Button
            variant="custom"
            className=" bg-black text-white active:bg-black/80"
            disabled={!!busy}
            onClick={() => social('apple')}
          >
            {busy === 'apple' ? '로그인 중…' : 'Apple로 시작하기'}
          </Button>
        )}
        <Button
          variant="custom"
          className=" bg-[#1877F2] text-white active:bg-[#0f63d6]"
          disabled={!!busy}
          onClick={() => social('facebook')}
        >
          {busy === 'facebook' ? '로그인 중…' : '페이스북으로 시작하기'}
        </Button>
        <Link to="/auth/email" className="py-3 text-center text-sm text-ink/70 underline underline-offset-4">
          이메일로 로그인 · 가입
        </Link>
        <ErrorText>{error}</ErrorText>
      </div>
    </Screen>
  )
}
