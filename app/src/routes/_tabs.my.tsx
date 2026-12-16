import { useState } from 'react'
import { createFileRoute, useNavigate } from '@tanstack/react-router'
import { Button, ErrorText } from '~/components/ui'
import { errorMessage } from '~/lib/api/errors'
import { useAuth, useMe } from '~/lib/auth-context'
import { CAPTION_THEMES } from '~/lib/themes'
import { userService } from '~/services/user.service'

export const Route = createFileRoute('/_tabs/my')({
  component: MyScreen,
})

const PROVIDER_LABEL: Record<string, string> = {
  google: '구글',
  apple: 'Apple',
  facebook: '페이스북',
  kakao: '카카오',
  password: '이메일',
}

function MyScreen() {
  const { user, adapter } = useAuth()
  const me = useMe()
  const navigate = useNavigate()
  const [confirming, setConfirming] = useState(false)
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const theme = CAPTION_THEMES.find((t) => t.key === me.data?.captionTheme)

  async function signOut() {
    await adapter?.signOut()
    await navigate({ to: '/auth/login', replace: true })
  }

  async function deleteAccount() {
    if (!user) return
    setBusy(true)
    setError(null)
    try {
      await userService.deleteMe(user)
      await adapter?.signOut()
      await navigate({ to: '/auth/login', replace: true })
    } catch (e) {
      setError(errorMessage(e))
    } finally {
      setBusy(false)
    }
  }

  return (
    <>
      <header className="flex h-14 items-center">
        <h1 className="text-lg font-bold">마이</h1>
      </header>

      <section className="rounded-2xl bg-white p-5">
        <div className="flex items-center gap-4">
          <div className="flex h-16 w-16 items-center justify-center rounded-full bg-brand-100 text-3xl">🙂</div>
          <div>
            <p className="text-lg font-bold">{me.data?.nickname}</p>
            <p className="text-sm text-ink/50">{me.data?.email ?? '이메일 없음'}</p>
          </div>
        </div>
        <dl className="mt-5 grid grid-cols-[auto_1fr] gap-x-4 gap-y-2 text-sm">
          <dt className="text-ink/50">로그인</dt>
          <dd>{me.data?.providers.map((p) => PROVIDER_LABEL[p] ?? p).join(', ')}</dd>
          <dt className="text-ink/50">기본 테마</dt>
          <dd>
            {theme?.emoji} {theme?.label}
          </dd>
        </dl>
        <Button variant="outline" className="mt-5" onClick={() => navigate({ to: '/auth/profile' })}>
          프로필 수정
        </Button>
      </section>

      <section className="mt-4 flex flex-col gap-2">
        <Button variant="outline" onClick={signOut}>
          로그아웃
        </Button>
        {!confirming ? (
          <Button variant="ghost" className="text-sm" onClick={() => setConfirming(true)}>
            탈퇴하기
          </Button>
        ) : (
          <div className="rounded-2xl bg-white p-4 text-sm">
            <p className="font-semibold">정말 탈퇴할까요?</p>
            <p className="mt-1 text-ink/60">친구 집·사진·포켓북이 모두 지워지고 되돌릴 수 없어요.</p>
            <div className="mt-3 flex gap-2">
              <Button variant="outline" onClick={() => setConfirming(false)} disabled={busy}>
                취소
              </Button>
              <Button onClick={deleteAccount} disabled={busy}>
                {busy ? '처리 중…' : '탈퇴'}
              </Button>
            </div>
            <ErrorText>{error}</ErrorText>
          </div>
        )}
      </section>
    </>
  )
}
