import { useQuery } from '@tanstack/react-query'
import { createFileRoute, useNavigate } from '@tanstack/react-router'
import { CharacterForm } from '~/components/CharacterForm'
import { BackButton, ConfirmDelete, LoadError, Loading, PageTitle } from '~/components/ui'
import { characterQuery, housesQuery, useMarkCollectionStale, useRefreshCollection } from '~/lib/collection-queries'
import { collectionService } from '~/services/collection.service'

export const Route = createFileRoute('/_tabs/character/$characterId/edit')({
  component: EditCharacter,
})

function EditCharacter() {
  const { characterId } = Route.useParams()
  const navigate = useNavigate()
  const refresh = useRefreshCollection()
  const markStale = useMarkCollectionStale()
  const character = useQuery(characterQuery(characterId))
  const houses = useQuery(housesQuery())

  return (
    <>
      <div className="flex items-center">
        <BackButton />
        <PageTitle>캐릭터 수정</PageTitle>
      </div>
      {character.isPending || houses.isPending ? (
        <Loading />
      ) : character.isError ? (
        <LoadError error={character.error} onRetry={() => character.refetch()} />
      ) : houses.isError ? (
        <LoadError error={houses.error} onRetry={() => houses.refetch()} />
      ) : (
        <>
          <CharacterForm
            character={character.data}
            houses={houses.data}
            onSubmit={async (input) => {
              await collectionService.updateCharacter(characterId, input)
              await refresh()
              await navigate({ to: '/character/$characterId', params: { characterId }, replace: true })
            }}
          />
          <div className="mt-2">
            <ConfirmDelete
              label="캐릭터 지우기"
              title="이 캐릭터를 지울까요?"
              message={
                character.data.photoCount > 0
                  ? `앨범 사진 ${character.data.photoCount}장과 호감도도 모두 지워지고 되돌릴 수 없어요.`
                  : '지우면 되돌릴 수 없어요.'
              }
              onConfirm={async () => {
                await collectionService.deleteCharacter(characterId)
                await markStale()
                await navigate({ to: '/house/$houseId', params: { houseId: character.data.houseId }, replace: true })
              }}
            />
          </div>
        </>
      )}
    </>
  )
}
