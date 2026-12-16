import { createFileRoute } from '@tanstack/react-router'
import { EmptyTab } from '~/components/EmptyTab'

export const Route = createFileRoute('/_tabs/shoot')({
  component: () => <EmptyTab title="찍기" emoji="📸" message="캐릭터 프레임을 만들고 같이 찍어요." stage="2단계" />,
})
