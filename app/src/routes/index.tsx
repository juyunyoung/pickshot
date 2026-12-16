import { Navigate, createFileRoute } from '@tanstack/react-router'
import { useAuth, useMe } from '~/lib/auth-context'
import { Spinner } from '~/components/ui'

export const Route = createFileRoute('/')({
  component: Entry,
})

/** 시작 화면: 로그인 상태·프로필 여부로 보낼 곳을 정한다 */
function Entry() {
  const { status } = useAuth()
  const me = useMe()

  if (status === 'loading') return <Spinner />
  if (status === 'signedOut') return <Navigate to="/auth/login" replace />
  if (me.isPending) return <Spinner />
  if (me.isError) return <Navigate to="/auth/login" replace />
  return <Navigate to={me.data.profileCompleted ? '/home' : '/auth/terms'} replace />
}
