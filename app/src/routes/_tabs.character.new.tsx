import { useQuery } from '@tanstack/react-query'
import { Navigate, createFileRoute, useNavigate } from '@tanstack/react-router'
import { CharacterForm } from '~/components/CharacterForm'
import { BackButton, LoadError, Loading, PageTitle } from '~/components/ui'
import { housesQuery, useRefreshCollection } from '~/lib/collection-queries'
import { collectionService } from '~/services/collection.service'

export const Route = createFileRoute('/_tabs/character/new')({
  validateSearch: (s: Record<string, unknown>): { houseId?: string } =>
    typeof s.houseId === 'string' ? { houseId: s.houseId } : {},
  component: NewCharacter,
})

function NewCharacter() {
  const { houseId } = Route.useSearch()
  const navigate = useNavigate()
  const refresh = useRefreshCollection()
  const houses = useQuery(housesQuery())

  // 방금 등록한 작품이 빠진 예전 목록으로 판단하지 않게, 낡은 목록이면 새로 받을 때까지 기다린다
  const outdated = houses.isStale && !houses.isFetchedAfterMount

  if (!outdated && houses.data?.length === 0) return <Navigate to="/house/new" replace />

  return (
    <>
      <div className="flex items-center">
        <BackButton />
        <PageTitle>캐릭터 등록</PageTitle>
      </div>
      {houses.isPending || outdated ? (
        <Loading />
      ) : houses.isError ? (
        <LoadError error={houses.error} onRetry={() => houses.refetch()} />
      ) : (
        <CharacterForm
          houses={houses.data}
          houseId={houseId}
          onSubmit={async (input) => {
            const c = await collectionService.createCharacter(input)
            void refresh()
            await navigate({ to: '/character/$characterId', params: { characterId: c.id }, replace: true })
          }}
        />
      )}
    </>
  )
}
