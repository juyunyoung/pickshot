import { useState, type FormEvent } from 'react'
import { Link, createFileRoute } from '@tanstack/react-router'
import { Button, ErrorText, Input, Screen } from '~/components/ui'
import { getAuthAdapter } from '~/lib/auth'
import { authErrorMessage } from '~/lib/auth/errors'
import { errorMessage } from '~/lib/api/errors'
import { useAfterSignIn } from '~/lib/use-after-sign-in'
import { validateEmailForm } from '~/lib/validation'

export const Route = createFileRoute('/auth/email')({
  component: EmailScreen,
})

type Mode = 'signIn' | 'signUp' | 'reset'

function EmailScreen() {
  const afterSignIn = useAfterSignIn()
  const [mode, setMode] = useState<Mode>('signIn')
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [info, setInfo] = useState<string | null>(null)

  async function submit(e: FormEvent) {
    e.preventDefault()
    const invalid = validateEmailForm(email, mode === 'reset' ? null : password)
    if (invalid) return setError(invalid)
    setBusy(true)
    setError(null)
    setInfo(null)
    const auth = getAuthAdapter()
    try {
      if (mode === 'reset') {
        await auth.sendPasswordReset(email.trim())
        setInfo('비밀번호 재설정 메일을 보냈어요. 메일함을 확인해 주세요.')
        return
      }
      if (mode === 'signUp') {
        await auth.signUpWithEmail(email.trim(), password)
        setInfo('인증 메일을 보냈어요. 인증하지 않아도 계속 쓸 수 있어요.')
      } else {
        await auth.signInWithEmail(email.trim(), password)
      }
      await afterSignIn()
    } catch (err) {
      setError(authErrorMessage(err) ?? errorMessage(err))
    } finally {
      setBusy(false)
    }
  }

  const title = { signIn: '이메일 로그인', signUp: '이메일 가입', reset: '비밀번호 찾기' }[mode]

  return (
    <Screen
      title={title}
      back={
        <Link to="/auth/login" className="-ml-2 px-2 text-xl" aria-label="뒤로">
          ‹
        </Link>
      }
    >
      <form onSubmit={submit} className="mt-4 flex flex-col gap-3">
        <Input type="email" inputMode="email" autoComplete="email" placeholder="이메일" value={email} onChange={(e) => setEmail(e.target.value)} />
        {mode !== 'reset' && (
          <Input
            type="password"
            autoComplete={mode === 'signUp' ? 'new-password' : 'current-password'}
            placeholder={mode === 'signUp' ? '비밀번호 (8자 이상)' : '비밀번호'}
            value={password}
            onChange={(e) => setPassword(e.target.value)}
          />
        )}
        <ErrorText>{error}</ErrorText>
        {info && <p className="text-sm text-ink/70">{info}</p>}
        <Button type="submit" disabled={busy}>
          {busy ? '잠시만요…' : { signIn: '로그인', signUp: '가입하기', reset: '재설정 메일 보내기' }[mode]}
        </Button>
      </form>

      <div className="mt-6 flex justify-center gap-4 text-sm text-ink/60">
        {mode !== 'signIn' && <button onClick={() => setMode('signIn')}>로그인</button>}
        {mode !== 'signUp' && <button onClick={() => setMode('signUp')}>가입하기</button>}
        {mode !== 'reset' && <button onClick={() => setMode('reset')}>비밀번호 찾기</button>}
      </div>
    </Screen>
  )
}
