import { useQuery } from '@tanstack/react-query'
import { Link, createFileRoute } from '@tanstack/react-router'
import { ComingSoon } from '~/components/EmptyTab'
import { Cover, EmptyNote } from '~/components/collection'
import { LoadError, Loading, PageTitle } from '~/components/ui'
import { charactersQuery } from '~/lib/collection-queries'

type Section = 'album' | 'pocketbook'

export const Route = createFileRoute('/_tabs/keep')({
  validateSearch: (s: Record<string, unknown>): { section?: Section } =>
    s.section === 'pocketbook' ? { section: 'pocketbook' } : {},
  component: KeepScreen,
})

const SECTIONS: { key: Section; label: string }[] = [
  { key: 'album', label: '앨범' },
  { key: 'pocketbook', label: '포켓북' },
]

function KeepScreen() {
  const { section = 'album' } = Route.useSearch()
  return (
    <>
      <PageTitle>보관하기</PageTitle>
      <div className="grid grid-cols-2 rounded-2xl bg-brand-100 p-1">
        {SECTIONS.map((s) => (
          <Link
            key={s.key}
            to="/keep"
            search={s.key === 'album' ? {} : { section: s.key }}
            replace
            aria-current={section === s.key ? 'page' : undefined}
            className={`flex h-11 items-center justify-center rounded-xl text-sm font-semibold ${
              section === s.key ? 'bg-white text-ink' : 'text-ink/60'
            }`}
          >
            {s.label}
          </Link>
        ))}
      </div>
      {section === 'album' ? (
        <Albums />
      ) : (
        <ComingSoon emoji="📒" message="한 줄 문장을 붙인 사진과 포토카드가 모여요." />
      )}
    </>
  )
}

function Albums() {
  const characters = useQuery(charactersQuery())
  if (characters.isPending) return <Loading />
  if (characters.isError) return <LoadError error={characters.error} onRetry={() => characters.refetch()} />
  if (characters.data.length === 0) {
    return <EmptyNote emoji="🖼️">모으기에서 캐릭터를 등록하면 앨범이 생겨요.</EmptyNote>
  }
  return (
    <ul className="mt-4 grid grid-cols-2 gap-3">
      {characters.data.map((c) => (
        <li key={c.id}>
          <Link
            to="/character/$characterId"
            params={{ characterId: c.id }}
            className="block overflow-hidden rounded-2xl bg-white active:opacity-80"
          >
            <Cover url={c.coverUrl} name={c.name} className="aspect-square w-full" />
            <div className="p-3">
              <p className="truncate text-[15px] font-semibold">{c.name}</p>
              <p className="mt-0.5 text-xs text-ink/60">사진 {c.photoCount}장</p>
            </div>
          </Link>
        </li>
      ))}
    </ul>
  )
}
