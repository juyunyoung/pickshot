import { useQuery } from '@tanstack/react-query'
import { Link, createFileRoute, useNavigate } from '@tanstack/react-router'
import { CharacterRow, EmptyNote, HouseCard } from '~/components/collection'
import { Button, LoadError, Loading, PageTitle } from '~/components/ui'
import { charactersQuery, housesQuery } from '~/lib/collection-queries'

export const Route = createFileRoute('/_tabs/collect')({
  component: CollectScreen,
})

function CollectScreen() {
  const houses = useQuery(housesQuery())
  const characters = useQuery(charactersQuery())
  const navigate = useNavigate()

  if (houses.isPending) return <Loading />
  if (houses.isError) return <LoadError error={houses.error} onRetry={() => houses.refetch()} />

  if (houses.data.length === 0) {
    return (
      <>
        <PageTitle>모으기</PageTitle>
        <EmptyNote emoji="🏠">
          좋아하는 작품을 먼저 등록해 보세요.
          <br />그 안에 캐릭터를 모을 수 있어요.
        </EmptyNote>
        <Button onClick={() => navigate({ to: '/house/new' })}>첫 작품 등록하기</Button>
      </>
    )
  }

  return (
    <>
      <PageTitle
        action={
          <Link to="/house/new" className="flex h-11 shrink-0 items-center text-sm font-semibold text-brand-600">
            작품 등록
          </Link>
        }
      >
        모으기
      </PageTitle>
      <ul className="grid grid-cols-2 gap-3">
        {houses.data.map((h) => (
          <li key={h.id}>
            <HouseCard house={h} />
          </li>
        ))}
      </ul>

      {characters.data && characters.data.length > 0 && (
        <section className="mt-8">
          <h2 className="mb-3 text-[15px] font-bold">친구 순위</h2>
          <ul className="flex flex-col gap-2">
            {characters.data.map((c) => (
              <li key={c.id}>
                <CharacterRow character={c} />
              </li>
            ))}
          </ul>
        </section>
      )}
    </>
  )
}
