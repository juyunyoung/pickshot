import { useRef, useState } from 'react'
import { flushSync } from 'react-dom'
import { useInfiniteQuery, useQuery } from '@tanstack/react-query'
import type { PhotoSource } from '~/lib/api/types'
import { errorMessage } from '~/lib/api/errors'
import { photoQuery, photosQuery, useRefreshCollection } from '~/lib/collection-queries'
import { prepareImage } from '~/lib/image'
import { collectionService } from '~/services/collection.service'
import { EmptyNote } from './collection'
import { Button, ConfirmDelete, ErrorText, LoadError, Loading } from './ui'

const SOURCE_LABEL: Record<PhotoSource, string> = {
  upload: '업로드',
  frame_shot: '프레임 촬영',
  composite: 'AI 합성',
}

export function Album({ characterId, onOpen }: { characterId: string; onOpen: (photoId: string) => void }) {
  const photos = useInfiniteQuery(photosQuery(characterId))
  const items = photos.data?.pages.flatMap((p) => p.items) ?? []

  return (
    <section>
      <div className="flex items-center justify-between">
        <h2 className="text-[15px] font-bold">앨범</h2>
      </div>
      <PhotoAdder characterId={characterId} />
      {photos.isPending ? (
        <Loading />
      ) : photos.isError && items.length === 0 ? (
        <LoadError error={photos.error} onRetry={() => photos.refetch()} />
      ) : items.length === 0 ? (
        <EmptyNote emoji="🖼️">사진을 넣으면 호감도가 1씩 올라요.</EmptyNote>
      ) : (
        <>
          <ul className="mt-3 grid grid-cols-3 gap-1.5">
            {items.map((p) => (
              <li key={p.id}>
                <button
                  type="button"
                  aria-label={`${formatDate(p.createdAt)} 사진 크게 보기`}
                  className="block aspect-square w-full overflow-hidden rounded-xl bg-brand-100 active:opacity-80"
                  onClick={() => onOpen(p.id)}
                >
                  <img src={p.thumbUrl} alt="" loading="lazy" className="h-full w-full object-cover" />
                </button>
              </li>
            ))}
          </ul>
          {photos.hasNextPage && (
            <Button
              variant="outline"
              className="mt-3"
              disabled={photos.isFetchingNextPage}
              onClick={() => photos.fetchNextPage()}
            >
              {photos.isFetchingNextPage ? '불러오는 중…' : '더 보기'}
            </Button>
          )}
        </>
      )}
    </section>
  )
}

function PhotoAdder({ characterId }: { characterId: string }) {
  const refresh = useRefreshCollection()
  const input = useRef<HTMLInputElement>(null)
  const [progress, setProgress] = useState<{ done: number; total: number } | null>(null)
  const [error, setError] = useState<string | null>(null)

  /** 한 장씩 차례로. 일부가 실패해도 나머지는 넣고, 몇 장이 안 됐는지 알려 준다. */
  async function add(files: File[]) {
    if (files.length === 0) return
    setError(null)
    let failed = 0
    let reason = ''
    for (const [i, file] of files.entries()) {
      setProgress({ done: i, total: files.length })
      try {
        await collectionService.addPhoto(characterId, await prepareImage(file))
      } catch (e) {
        failed += 1
        reason = errorMessage(e)
      }
    }
    setProgress(null)
    if (failed > 0) setError(files.length === 1 ? reason : `${failed}장을 넣지 못했어요. ${reason}`)
    if (failed < files.length) await refresh()
  }

  return (
    <div className="mt-3 flex flex-col gap-2">
      <Button type="button" disabled={!!progress} onClick={() => input.current?.click()}>
        {progress ? `넣는 중… ${progress.done + 1}/${progress.total}` : '사진 넣기'}
      </Button>
      <input
        ref={input}
        type="file"
        accept="image/*"
        multiple
        aria-label="앨범에 넣을 사진"
        className="hidden"
        onChange={(e) => {
          void add([...(e.target.files ?? [])])
          e.target.value = ''
        }}
      />
      <ErrorText>{error}</ErrorText>
    </div>
  )
}

/** 사진 한 장 크게 보기 */
export function PhotoViewer({
  characterId,
  photoId,
  onClose,
}: {
  characterId: string
  photoId: string
  onClose: () => void
}) {
  const [deleted, setDeleted] = useState(false)
  // 지운 뒤 닫히는 사이에 없는 사진을 다시 부르지 않는다
  const photo = useQuery({ ...photoQuery(characterId, photoId), enabled: !deleted })
  const refresh = useRefreshCollection()

  async function remove() {
    await collectionService.deletePhoto(characterId, photoId)
    flushSync(() => setDeleted(true))
    onClose()
    await refresh()
  }

  return (
    <div role="dialog" aria-modal="true" aria-label="사진" className="fixed inset-0 z-20 overflow-y-auto bg-ink text-white">
      <div className="safe-top safe-bottom mx-auto flex min-h-full max-w-md flex-col px-5 pb-6">
        <div className="flex h-14 items-center justify-between">
          <p className="text-sm text-white/80">
            {photo.data && `${formatDate(photo.data.createdAt)} · ${SOURCE_LABEL[photo.data.source]}`}
          </p>
          <button type="button" className="h-11 px-2 text-[15px] font-semibold" onClick={onClose}>
            닫기
          </button>
        </div>
        <div className="flex flex-1 items-center justify-center">
          {photo.isPending ? (
            <Loading />
          ) : photo.isError ? (
            <p role="alert" className="text-[15px] text-white/80">
              {errorMessage(photo.error)}
            </p>
          ) : (
            <img
              src={photo.data.imageUrl ?? photo.data.thumbUrl}
              width={photo.data.width}
              height={photo.data.height}
              alt=""
              className="max-h-[75dvh] w-auto rounded-xl object-contain"
            />
          )}
        </div>
        <div className="mt-4 [&>button]:text-white/80">
          <ConfirmDelete
            label="사진 지우기"
            title="이 사진을 지울까요?"
            message="되돌릴 수 없어요. 쌓인 호감도는 그대로 남아요."
            onConfirm={remove}
          />
        </div>
      </div>
    </div>
  )
}

function formatDate(iso: string) {
  return new Date(iso).toLocaleDateString('ko-KR', { year: 'numeric', month: 'long', day: 'numeric' })
}
