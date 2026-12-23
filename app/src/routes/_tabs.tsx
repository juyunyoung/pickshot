import { useEffect } from 'react'
import { Link, Navigate, Outlet, createFileRoute, useLocation } from '@tanstack/react-router'
import { Spinner } from '~/components/ui'
import { useAuth, useMe } from '~/lib/auth-context'
import { deviceService } from '~/services/device.service'

export const Route = createFileRoute('/_tabs')({
  component: TabsLayout,
})

const TABS = [
  { to: '/shoot', label: '찍기', icon: '📸', under: ['/shoot'] },
  { to: '/keep', label: '보관하기', icon: '🖼️', under: ['/keep'] },
  { to: '/record', label: '기록하기', icon: '✏️', under: ['/record'] },
  { to: '/collect', label: '모으기', icon: '🧺', under: ['/collect', '/house', '/character'] },
] as const

function TabsLayout() {
  const { status } = useAuth()
  const me = useMe()
  const pathname = useLocation({ select: (l) => l.pathname })
  const ready = status === 'signedIn' && me.data?.profileCompleted

  useEffect(() => {
    if (ready) deviceService.registerPush().catch(() => undefined)
  }, [ready])

  if (status === 'loading') return <Spinner />
  if (status === 'signedOut') return <Navigate to="/auth/login" replace />
  if (me.isPending) return <Spinner />
  if (me.isError) return <Navigate to="/" replace />
  if (!me.data.profileCompleted) return <Navigate to="/auth/terms" replace />

  return (
    <div className="mx-auto flex min-h-dvh max-w-md flex-col">
      <header className="safe-top px-5">
        <div className="flex h-12 items-center justify-between">
          <p className="text-[15px] font-bold text-brand-600">픽샷</p>
          <div className="-mr-2 flex">
            <TopButton to="/home" label="홈" icon="🏠" />
            <TopButton to="/my" label="나의 계정" icon="🙂" />
          </div>
        </div>
      </header>
      <main className="flex-1 px-5 pb-28">
        <Outlet />
      </main>
      <nav className="safe-bottom fixed inset-x-0 bottom-0 border-t border-ink/10 bg-white/95 backdrop-blur">
        <ul className="mx-auto grid max-w-md grid-cols-4">
          {TABS.map((t) => (
            <li key={t.to}>
              <Link
                to={t.to}
                className={`flex h-16 flex-col items-center justify-center gap-0.5 text-[11px] ${
                  t.under.some((u) => pathname === u || pathname.startsWith(`${u}/`))
                    ? 'font-semibold text-brand-600'
                    : 'text-ink/60'
                }`}
              >
                <span className="text-xl">{t.icon}</span>
                {t.label}
              </Link>
            </li>
          ))}
        </ul>
      </nav>
    </div>
  )
}

function TopButton({ to, label, icon }: { to: '/home' | '/my'; label: string; icon: string }) {
  return (
    <Link
      to={to}
      aria-label={label}
      className="flex h-11 w-11 items-center justify-center rounded-full text-xl"
      activeProps={{ className: 'bg-brand-100' }}
    >
      {icon}
    </Link>
  )
}
