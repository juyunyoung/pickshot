import { createFileRoute } from '@tanstack/react-router'
import { EmptyTab } from '~/components/EmptyTab'
import { useMe } from '~/lib/auth-context'

export const Route = createFileRoute('/_tabs/home')({
  component: Home,
})

function Home() {
  const me = useMe()
  return (
    <EmptyTab
      title={`${me.data?.nickname ?? ''}님의 친구 집`}
      emoji="🏠"
      message="최애 작품(집)과 캐릭터(친구)를 모아 둘 곳이에요."
      stage="1단계"
    />
  )
}
