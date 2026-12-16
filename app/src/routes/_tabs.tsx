import { useEffect } from 'react'
import { Link, Navigate, Outlet, createFileRoute } from '@tanstack/react-router'
import { Spinner } from '~/components/ui'
import { useAuth, useMe } from '~/lib/auth-context'
import { deviceService } from '~/services/device.service'

export const Route = createFileRoute('/_tabs')({
  component: TabsLayout,
})

const TABS = [
  { to: '/home', label: '친구 집', icon: '🏠' },
  { to: '/shoot', label: '찍기', icon: '📸' },
  { to: '/pocketbook', label: '포켓북', icon: '📒' },
  { to: '/album', label: '앨범', icon: '🖼️' },
  { to: '/my', label: '마이', icon: '🙂' },
] as const

function TabsLayout() {
  const { status } = useAuth()
  const me = useMe()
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
      <main className="safe-top flex-1 px-5 pb-24">
        <Outlet />
      </main>
      <nav className="safe-bottom fixed inset-x-0 bottom-0 border-t border-ink/10 bg-white/95 backdrop-blur">
        <ul className="mx-auto grid max-w-md grid-cols-5">
          {TABS.map((t) => (
            <li key={t.to}>
              <Link
                to={t.to}
                className="flex h-16 flex-col items-center justify-center gap-0.5 text-[11px] text-ink/50"
                activeProps={{ className: 'text-brand-600 font-semibold' }}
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
