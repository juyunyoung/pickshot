import { createFileRoute } from '@tanstack/react-router'
import { EmptyTab } from '~/components/EmptyTab'

export const Route = createFileRoute('/_tabs/album')({
  component: () => <EmptyTab title="앨범" emoji="🖼️" message="캐릭터별 사진이 여기에 쌓여요." stage="1단계" />,
})
