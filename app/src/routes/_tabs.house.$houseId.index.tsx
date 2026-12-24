import { useQuery } from '@tanstack/react-query'
import { Link, createFileRoute, useNavigate } from '@tanstack/react-router'
import { CharacterRow, Cover, EmptyNote } from '~/components/collection'
import { BackButton, Button, LoadError, Loading, PageTitle } from '~/components/ui'
import { charactersQuery, houseQuery } from '~/lib/collection-queries'

export const Route = createFileRoute('/_tabs/house/$houseId/')({
  component: HouseScreen,
})

function HouseScreen() {
  const { houseId } = Route.useParams()
  const navigate = useNavigate()
  const house = useQuery(houseQuery(houseId))
  const characters = useQuery(charactersQuery(houseId))

  return (
    <>
      <div className="flex items-center">
        <BackButton />
        <div className="min-w-0 flex-1">
          <PageTitle
            action={
              <Link
                to="/house/$houseId/edit"
                params={{ houseId }}
                className="flex h-11 shrink-0 items-center text-sm font-semibold text-brand-600"
              >
                수정
              </Link>
            }
          >
            {house.data?.title}
          </PageTitle>
        </div>
      </div>
      {house.isPending || characters.isPending ? (
        <Loading />
      ) : house.isError ? (
        <LoadError error={house.error} onRetry={() => house.refetch()} />
      ) : characters.isError ? (
        <LoadError error={characters.error} onRetry={() => characters.refetch()} />
      ) : (
        <>
          {house.data.coverUrl && (
            <Cover url={house.data.coverUrl} name={house.data.title} className="aspect-[16/10] w-full rounded-2xl" />
          )}
          {house.data.memo && <p className="mt-3 whitespace-pre-wrap text-[15px] text-ink/80">{house.data.memo}</p>}
          <h2 className="mb-3 mt-6 text-[15px] font-bold">친구 {characters.data.length}명</h2>
          {characters.data.length === 0 ? (
            <EmptyNote emoji="👋">이 작품에서 좋아하는 캐릭터를 등록해 보세요.</EmptyNote>
          ) : (
            <ul className="mb-4 flex flex-col gap-2">
              {characters.data.map((c) => (
                <li key={c.id}>
                  <CharacterRow character={c} />
                </li>
              ))}
            </ul>
          )}
          <Button onClick={() => navigate({ to: '/character/new', search: { houseId } })}>캐릭터 등록하기</Button>
        </>
      )}
    </>
  )
}
