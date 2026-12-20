import type { ButtonHTMLAttributes, InputHTMLAttributes, ReactNode } from 'react'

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
      className="h-12 w-full rounded-2xl border border-ink/15 bg-white px-4 text-[15px] outline-none focus:border-brand-500"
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
