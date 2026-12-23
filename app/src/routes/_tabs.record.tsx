import { createFileRoute } from '@tanstack/react-router'
import { EmptyTab } from '~/components/EmptyTab'

export const Route = createFileRoute('/_tabs/record')({
  component: () => <EmptyTab title="기록하기" emoji="✏️" message="오늘 하루를 4컷 만화 일기로 남겨요." />,
})
