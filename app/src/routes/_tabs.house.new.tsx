import { createFileRoute, useNavigate } from '@tanstack/react-router'
import { HouseForm } from '~/components/HouseForm'
import { BackButton, PageTitle } from '~/components/ui'
import { useRefreshCollection } from '~/lib/collection-queries'
import { collectionService } from '~/services/collection.service'

export const Route = createFileRoute('/_tabs/house/new')({
  component: NewHouse,
})

function NewHouse() {
  const navigate = useNavigate()
  const refresh = useRefreshCollection()
  return (
    <>
      <div className="flex items-center">
        <BackButton />
        <PageTitle>작품 등록</PageTitle>
      </div>
      <HouseForm
        onSubmit={async (input) => {
          const house = await collectionService.createHouse(input)
          void refresh()
          await navigate({ to: '/house/$houseId', params: { houseId: house.id }, replace: true })
        }}
      />
    </>
  )
}
