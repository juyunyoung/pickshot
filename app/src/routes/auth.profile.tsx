import { useEffect, useRef, useState } from 'react'
import { Navigate, createFileRoute, useNavigate } from '@tanstack/react-router'
import { useQueryClient } from '@tanstack/react-query'
import { Button, ErrorText, Input, Screen, Spinner } from '~/components/ui'
import type { CaptionTheme } from '~/lib/api/types'
import { errorMessage } from '~/lib/api/errors'
import { meQueryKey, useAuth, useMe } from '~/lib/auth-context'
import { CAPTION_THEMES } from '~/lib/themes'
import { validateNickname } from '~/lib/validation'
import { userService } from '~/services/user.service'

export const Route = createFileRoute('/auth/profile')({
  component: ProfileScreen,
})

/** 프로필 만들기: 닉네임 + 기본 테마. (프로필 이미지는 1단계 업로드 API 후, 내 아바타는 4단계) */
function ProfileScreen() {
  const { status, user } = useAuth()
  const me = useMe()
  const navigate = useNavigate()
  const queryClient = useQueryClient()
  const [nickname, setNickname] = useState('')
  const [theme, setTheme] = useState<CaptionTheme>('plain')
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState<string | null>(null)

  // 서버 값으로 처음 한 번만 채운다 (이후 다시 불러와도 사용자가 고른 값 유지)
  const filled = useRef(false)
  useEffect(() => {
    if (me.data && !filled.current) {
      filled.current = true
      setNickname((n) => n || me.data.nickname || me.data.displayName || '')
      setTheme(me.data.captionTheme)
    }
  }, [me.data])

  if (status === 'loading') return <Spinner />
  if (!user) return <Navigate to="/auth/login" replace />

  async function save() {
    const invalid = validateNickname(nickname)
    if (invalid) return setError(invalid)
    setBusy(true)
    setError(null)
    try {
      const saved = await userService.upsertMe(user!, { nickname: nickname.trim(), captionTheme: theme })
      queryClient.setQueryData(meQueryKey(user!.uid), saved)
      await navigate({ to: '/home', replace: true })
    } catch (e) {
      setError(errorMessage(e))
    } finally {
      setBusy(false)
    }
  }

  return (
    <Screen title="프로필 만들기">
      <label className="mt-4 text-sm font-semibold" htmlFor="nickname">
        닉네임
      </label>
      <div className="mt-2">
        <Input id="nickname" maxLength={20} placeholder="친구들이 부를 이름" value={nickname} onChange={(e) => setNickname(e.target.value)} />
      </div>

      <p className="mt-8 text-sm font-semibold">좋아하는 분위기</p>
      <p className="mt-1 text-xs text-ink/50">포켓북 벽과 한 줄 문장 말투에 쓰여요. 나중에 바꿀 수 있어요.</p>
      <div className="mt-3 grid grid-cols-2 gap-2">
        {CAPTION_THEMES.map((t) => (
          <button
            key={t.key}
            type="button"
            onClick={() => setTheme(t.key)}
            className={`rounded-2xl border p-3 text-left transition ${
              theme === t.key ? 'border-brand-500 bg-brand-100' : 'border-ink/10 bg-white'
            }`}
          >
            <div className="text-lg">
              {t.emoji} <span className="text-[15px] font-semibold">{t.label}</span>
            </div>
            <div className="mt-1 text-xs text-ink/60">{t.sample}</div>
          </button>
        ))}
      </div>

      <div className="mt-auto flex flex-col gap-2 pt-6">
        <ErrorText>{error}</ErrorText>
        <Button disabled={busy} onClick={save}>
          {busy ? '저장 중…' : '시작하기'}
        </Button>
      </div>
    </Screen>
  )
}
