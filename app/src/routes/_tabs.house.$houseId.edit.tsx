import { useQuery } from '@tanstack/react-query'
import { createFileRoute, useNavigate } from '@tanstack/react-router'
import { HouseForm } from '~/components/HouseForm'
import { BackButton, ConfirmDelete, LoadError, Loading, PageTitle } from '~/components/ui'
import { houseQuery, useMarkCollectionStale, useRefreshCollection } from '~/lib/collection-queries'
import { collectionService } from '~/services/collection.service'

export const Route = createFileRoute('/_tabs/house/$houseId/edit')({
  component: EditHouse,
})

function EditHouse() {
  const { houseId } = Route.useParams()
  const navigate = useNavigate()
  const refresh = useRefreshCollection()
  const markStale = useMarkCollectionStale()
  const house = useQuery(houseQuery(houseId))

  return (
    <>
      <div className="flex items-center">
        <BackButton />
        <PageTitle>작품 수정</PageTitle>
      </div>
      {house.isPending ? (
        <Loading />
      ) : house.isError ? (
        <LoadError error={house.error} onRetry={() => house.refetch()} />
      ) : (
        <>
          <HouseForm
            house={house.data}
            onSubmit={async (input) => {
              await collectionService.updateHouse(houseId, input)
              await refresh()
              await navigate({ to: '/house/$houseId', params: { houseId }, replace: true })
            }}
          />
          <div className="mt-2">
            <ConfirmDelete
              label="작품 지우기"
              title="이 작품을 지울까요?"
              message={
                house.data.characterCount > 0
                  ? `등록한 캐릭터 ${house.data.characterCount}명과 앨범 사진도 모두 지워지고 되돌릴 수 없어요.`
                  : '지우면 되돌릴 수 없어요.'
              }
              onConfirm={async () => {
                await collectionService.deleteHouse(houseId)
                await markStale()
                await navigate({ to: '/collect', replace: true })
              }}
            />
          </div>
        </>
      )}
    </>
  )
}
