import { useState } from 'react'
import { Navigate, createFileRoute, useNavigate } from '@tanstack/react-router'
import { Button, ErrorText, Screen, Spinner } from '~/components/ui'
import type { ConsentType } from '~/lib/api/types'
import { errorMessage } from '~/lib/api/errors'
import { useAuth } from '~/lib/auth-context'
import { CONSENTS, requiredAgreed, toConsentItems } from '~/lib/consents'
import { userService } from '~/services/user.service'

export const Route = createFileRoute('/auth/terms')({
  component: TermsScreen,
})

function TermsScreen() {
  const { status, user } = useAuth()
  const navigate = useNavigate()
  const [checked, setChecked] = useState<Partial<Record<ConsentType, boolean>>>({})
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState<string | null>(null)

  if (status === 'loading') return <Spinner />
  if (!user) return <Navigate to="/auth/login" replace />

  const allChecked = CONSENTS.every((c) => checked[c.type])
  const toggleAll = () => setChecked(Object.fromEntries(CONSENTS.map((c) => [c.type, !allChecked])))

  async function next() {
    setBusy(true)
    setError(null)
    try {
      await userService.recordConsents(user!, toConsentItems(checked))
      await navigate({ to: '/auth/profile', replace: true })
    } catch (e) {
      setError(errorMessage(e))
    } finally {
      setBusy(false)
    }
  }

  return (
    <Screen title="약관 동의">
      <p className="mt-2 text-sm text-ink/60">픽샷을 시작하려면 아래 내용에 동의해 주세요.</p>
      <div className="mt-6 rounded-2xl bg-white p-2">
        <label className="flex items-center gap-3 rounded-xl px-3 py-3 font-semibold">
          <input type="checkbox" className="h-5 w-5 accent-brand-500" checked={allChecked} onChange={toggleAll} />
          모두 동의
        </label>
        <div className="mx-3 border-t border-ink/10" />
        {CONSENTS.map((c) => (
          <label key={c.type} className="flex items-center gap-3 rounded-xl px-3 py-3 text-[15px]">
            <input
              type="checkbox"
              className="h-5 w-5 accent-brand-500"
              checked={!!checked[c.type]}
              onChange={(e) => setChecked((prev) => ({ ...prev, [c.type]: e.target.checked }))}
            />
            <span className="flex-1">{c.label}</span>
            <span className={`text-xs ${c.required ? 'text-brand-600' : 'text-ink/40'}`}>{c.required ? '필수' : '선택'}</span>
          </label>
        ))}
      </div>
      <div className="mt-auto flex flex-col gap-2 pt-6">
        <ErrorText>{error}</ErrorText>
        <Button disabled={!requiredAgreed(checked) || busy} onClick={next}>
          {busy ? '잠시만요…' : '다음'}
        </Button>
      </div>
    </Screen>
  )
}
