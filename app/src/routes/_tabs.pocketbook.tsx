import { createFileRoute } from '@tanstack/react-router'
import { EmptyTab } from '~/components/EmptyTab'

export const Route = createFileRoute('/_tabs/pocketbook')({
  component: () => <EmptyTab title="포켓북" emoji="📒" message="한 줄 문장을 붙인 사진과 포토카드가 모여요." stage="2단계" />,
})
