import { useState, type ButtonHTMLAttributes, type InputHTMLAttributes, type ReactNode, type TextareaHTMLAttributes } from 'react'
import { useCanGoBack, useRouter } from '@tanstack/react-router'
import { errorMessage } from '~/lib/api/errors'

export function Button({
  variant = 'primary',
  className = '',
  ...props
}: ButtonHTMLAttributes<HTMLButtonElement> & { variant?: 'primary' | 'outline' | 'ghost' | 'custom' }) {
  const styles = {
    primary: 'bg-brand-500 text-white active:bg-brand-600 disabled:bg-brand-300',
    outline: 'border border-ink/15 bg-white text-ink active:bg-ink/5 disabled:text-ink/40',
    ghost: 'text-ink/70 active:bg-ink/5',
    // 브랜드 색 버튼(카카오·애플·페이스북): 색은 className으로
    custom: 'disabled:opacity-50',
  }[variant]
  return (
    <button
      className={`flex h-12 w-full items-center justify-center gap-2 rounded-2xl px-4 text-[15px] font-semibold transition ${styles} ${className}`}
      {...props}
    />
  )
}

export function Input(props: InputHTMLAttributes<HTMLInputElement>) {
  return (
    <input
      className="h-12 w-full rounded-2xl border border-ink/15 bg-white px-4 text-[15px] font-normal outline-none focus:border-brand-500"
      {...props}
    />
  )
}

export function Screen({ title, children, back }: { title?: string; children: ReactNode; back?: ReactNode }) {
  return (
    <div className="safe-top mx-auto flex min-h-dvh max-w-md flex-col px-5 pb-8">
      {(title || back) && (
        <header className="flex h-14 items-center gap-2">
          {back}
          {title && <h1 className="text-lg font-bold">{title}</h1>}
        </header>
      )}
      {children}
    </div>
  )
}

export function ErrorText({ children }: { children: ReactNode }) {
  if (!children) return null
  return (
    <p role="alert" className="text-sm text-brand-600">
      {children}
    </p>
  )
}

export function Spinner() {
  return (
    <div className="flex min-h-dvh items-center justify-center">
      <div className="h-8 w-8 animate-spin rounded-full border-4 border-brand-100 border-t-brand-500" />
    </div>
  )
}

export function Textarea(props: TextareaHTMLAttributes<HTMLTextAreaElement>) {
  return (
    <textarea
      className="min-h-28 w-full resize-none rounded-2xl border border-ink/15 bg-white px-4 py-3 text-[15px] font-normal outline-none focus:border-brand-500"
      {...props}
    />
  )
}

/** 탭 화면 제목. action 은 오른쪽 작은 버튼 자리 */
export function PageTitle({ children, action }: { children: ReactNode; action?: ReactNode }) {
  return (
    <div className="flex min-h-14 items-center justify-between gap-3">
      <h1 className="min-w-0 truncate text-lg font-bold">{children}</h1>
      {action}
    </div>
  )
}

export function BackButton() {
  const router = useRouter()
  const canGoBack = useCanGoBack()
  return (
    <button
      type="button"
      aria-label="뒤로"
      className="-ml-3 flex h-11 w-11 shrink-0 items-center justify-center rounded-full text-2xl text-ink/70 active:bg-ink/5"
      onClick={() => (canGoBack ? router.history.back() : router.navigate({ to: '/collect' }))}
    >
      ‹
    </button>
  )
}

/** 화면 안에서 불러오는 중 */
export function Loading() {
  return (
    <div role="status" aria-label="불러오는 중" className="flex justify-center py-16">
      <div className="h-7 w-7 animate-spin rounded-full border-4 border-brand-100 border-t-brand-500" />
    </div>
  )
}

export function LoadError({ error, onRetry }: { error: unknown; onRetry: () => void }) {
  return (
    <div className="flex flex-col items-center gap-4 py-16 text-center">
      <p role="alert" className="text-[15px] text-ink/70">
        {errorMessage(error)}
      </p>
      <Button variant="outline" className="!w-auto px-6" onClick={onRetry}>
        다시 시도
      </Button>
    </div>
  )
}

/** 지우기처럼 되돌릴 수 없는 일은 한 번 더 묻는다. onConfirm 이 실패하면 이유를 보여 준다. */
export function ConfirmDelete({
  label,
  title,
  message,
  onConfirm,
}: {
  label: string
  title: string
  message: string
  onConfirm: () => Promise<void>
}) {
  const [open, setOpen] = useState(false)
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState<string | null>(null)

  if (!open) {
    return (
      <Button type="button" variant="ghost" className="text-sm" onClick={() => setOpen(true)}>
        {label}
      </Button>
    )
  }

  async function confirm() {
    setBusy(true)
    setError(null)
    try {
      await onConfirm()
    } catch (e) {
      setError(errorMessage(e))
      setBusy(false)
    }
  }

  return (
    <div className="rounded-2xl bg-white p-4 text-sm text-ink">
      <p className="font-semibold">{title}</p>
      <p className="mt-1 text-ink/60">{message}</p>
      <div className="my-3 flex gap-2">
        <Button type="button" variant="outline" onClick={() => setOpen(false)} disabled={busy}>
          취소
        </Button>
        <Button type="button" onClick={confirm} disabled={busy}>
          {busy ? '지우는 중…' : '지우기'}
        </Button>
      </div>
      <ErrorText>{error}</ErrorText>
    </div>
  )
}
