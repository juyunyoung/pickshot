import { useQuery } from '@tanstack/react-query'
import { Link, createFileRoute, useRouter } from '@tanstack/react-router'
import { Album, PhotoViewer } from '~/components/Album'
import { Cover } from '~/components/collection'
import { BackButton, LoadError, Loading, PageTitle } from '~/components/ui'
import { characterQuery } from '~/lib/collection-queries'

export const Route = createFileRoute('/_tabs/character/$characterId/')({
  // 크게 보는 사진을 주소에 둬서, 뒤로 가기를 누르면 사진만 닫힌다
  validateSearch: (s: Record<string, unknown>): { photo?: string } =>
    typeof s.photo === 'string' ? { photo: s.photo } : {},
  component: CharacterScreen,
})

function CharacterScreen() {
  const { characterId } = Route.useParams()
  const { photo } = Route.useSearch()
  const navigate = Route.useNavigate()
  const router = useRouter()
  const character = useQuery(characterQuery(characterId))
  const c = character.data

  return (
    <>
      <div className="flex items-center">
        <BackButton />
        <div className="min-w-0 flex-1">
          <PageTitle
            action={
              <Link
                to="/character/$characterId/edit"
                params={{ characterId }}
                className="flex h-11 shrink-0 items-center text-sm font-semibold text-brand-600"
              >
                수정
              </Link>
            }
          >
            {c?.name}
          </PageTitle>
        </div>
      </div>
      {character.isPending ? (
        <Loading />
      ) : character.isError ? (
        <LoadError error={character.error} onRetry={() => character.refetch()} />
      ) : (
        c && (
          <>
            <section className="flex items-center gap-4 rounded-2xl bg-white p-4">
              <Cover url={c.coverUrl} name={c.name} className="h-24 w-24 rounded-2xl" />
              <div className="min-w-0">
                {c.favorite && <p className="text-sm font-semibold text-brand-600">최애</p>}
                <p className="text-[15px]">
                  호감도 <b>{c.affinity}</b>
                </p>
                <p className="text-[15px]">
                  친구 순위 <b>{c.rank}위</b>
                </p>
                <p className="text-[15px]">
                  사진 <b>{c.photoCount}장</b>
                </p>
              </div>
            </section>
            {c.memo && <p className="mt-3 whitespace-pre-wrap text-[15px] text-ink/80">{c.memo}</p>}
            <div className="mt-6">
              <Album
                characterId={characterId}
                onOpen={(id) => navigate({ search: { photo: id }, state: { fromAlbum: true }, resetScroll: false })}
              />
            </div>
          </>
        )
      )}
      {photo && (
        <PhotoViewer
          key={photo}
          characterId={characterId}
          photoId={photo}
          onClose={() => {
            // 앨범에서 열었으면 뒤로, 주소로 바로 들어왔으면 사진만 닫는다
            if (router.state.location.state.fromAlbum) router.history.back()
            else void navigate({ search: {}, replace: true })
          }}
        />
      )}
    </>
  )
}
