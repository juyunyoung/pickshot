import type { ReactNode } from 'react'
import { useQuery } from '@tanstack/react-query'
import { Link, createFileRoute, useNavigate } from '@tanstack/react-router'
import { CharacterRow, Cover, EmptyNote } from '~/components/collection'
import { Button, LoadError, Loading, PageTitle } from '~/components/ui'
import { useMe } from '~/lib/auth-context'
import { charactersQuery, recentPhotosQuery } from '~/lib/collection-queries'

export const Route = createFileRoute('/_tabs/home')({
  component: Home,
})

/** 홈: 최애 캐릭터 · 친구 순위 · 최근 사진 요약 (최근 일기는 4단계) */
function Home() {
  const me = useMe()
  return (
    <>
      <PageTitle>{`${me.data?.nickname ?? ''}님의 친구 집`}</PageTitle>
      <Summary />
    </>
  )
}

function Summary() {
  const navigate = useNavigate()
  const characters = useQuery(charactersQuery())
  const photos = useQuery(recentPhotosQuery())

  if (characters.isPending) return <Loading />
  if (characters.isError) return <LoadError error={characters.error} onRetry={() => characters.refetch()} />
  if (characters.data.length === 0) {
    return (
      <>
        <EmptyNote emoji="🏠">
          아직 친구가 없어요.
          <br />
          좋아하는 작품과 캐릭터를 모아 보세요.
        </EmptyNote>
        <Button onClick={() => navigate({ to: '/collect' })}>모으러 가기</Button>
      </>
    )
  }

  const favorites = characters.data.filter((c) => c.favorite)
  return (
    <div className="flex flex-col gap-8">
      {favorites.length > 0 && (
        <Section title="최애">
          <ul className="-mx-5 flex gap-3 overflow-x-auto px-5">
            {favorites.map((c) => (
              <li key={c.id} className="w-32 shrink-0">
                <Link to="/character/$characterId" params={{ characterId: c.id }} className="block active:opacity-80">
                  <Cover url={c.coverUrl} name={c.name} className="aspect-square w-full rounded-2xl" />
                  <p className="mt-2 truncate text-sm font-semibold">{c.name}</p>
                </Link>
              </li>
            ))}
          </ul>
        </Section>
      )}
      <Section title="친구 순위">
        <ul className="flex flex-col gap-2">
          {characters.data.slice(0, 3).map((c) => (
            <li key={c.id}>
              <CharacterRow character={c} />
            </li>
          ))}
        </ul>
      </Section>
      {photos.data && photos.data.length > 0 && (
        <Section title="최근 사진">
          <ul className="grid grid-cols-3 gap-1.5">
            {photos.data.map((p) => (
              <li key={p.id}>
                <Link
                  to="/character/$characterId"
                  params={{ characterId: p.characterId }}
                  search={{ photo: p.id }}
                  aria-label="최근 사진 보기"
                  className="block aspect-square overflow-hidden rounded-xl bg-brand-100 active:opacity-80"
                >
                  <img src={p.thumbUrl} alt="" className="h-full w-full object-cover" />
                </Link>
              </li>
            ))}
          </ul>
        </Section>
      )}
    </div>
  )
}

function Section({ title, children }: { title: string; children: ReactNode }) {
  return (
    <section>
      <h2 className="mb-3 text-[15px] font-bold">{title}</h2>
      {children}
    </section>
  )
}
