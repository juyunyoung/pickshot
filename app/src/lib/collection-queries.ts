import { infiniteQueryOptions, queryOptions, useQueryClient } from '@tanstack/react-query'
import { collectionService as service } from '~/services/collection.service'

// 사진 주소(서명 URL)는 받은 뒤 최소 15분 동안 쓸 수 있다. 그 전에 새로 받는다.
const staleTime = 10 * 60_000

const ROOT = 'collection'

export const housesQuery = () =>
  queryOptions({ queryKey: [ROOT, 'houses'], queryFn: service.listHouses, staleTime })

export const houseQuery = (id: string) =>
  queryOptions({ queryKey: [ROOT, 'house', id], queryFn: () => service.getHouse(id), staleTime })

export const charactersQuery = (houseId?: string) =>
  queryOptions({
    queryKey: [ROOT, 'characters', houseId ?? 'all'],
    queryFn: () => service.listCharacters(houseId),
    staleTime,
  })

export const characterQuery = (id: string) =>
  queryOptions({ queryKey: [ROOT, 'character', id], queryFn: () => service.getCharacter(id), staleTime })

export const photosQuery = (characterId: string) =>
  infiniteQueryOptions({
    queryKey: [ROOT, 'photos', characterId],
    queryFn: ({ pageParam }) => service.listPhotos(characterId, pageParam),
    initialPageParam: undefined as string | undefined,
    getNextPageParam: (last) => last.nextCursor ?? undefined,
    staleTime,
  })

export const recentPhotosQuery = () =>
  queryOptions({ queryKey: [ROOT, 'recent-photos'], queryFn: service.recentPhotos, staleTime })

export const photoQuery = (characterId: string, photoId: string) =>
  queryOptions({
    queryKey: [ROOT, 'photo', photoId],
    queryFn: () => service.getPhoto(characterId, photoId),
    staleTime,
  })

/** 무엇이든 바뀌면 순위·개수가 여러 화면에 걸쳐 달라지므로 모음 전체를 새로 받는다. */
export function useRefreshCollection() {
  const queryClient = useQueryClient()
  return () => queryClient.invalidateQueries({ queryKey: [ROOT] })
}

/** 삭제한 뒤: 지금 화면이 지워진 것을 다시 불러와 오류를 내지 않게, 보고 있지 않은 것만 표시해 둔다. */
export function useMarkCollectionStale() {
  const queryClient = useQueryClient()
  return () => queryClient.invalidateQueries({ queryKey: [ROOT], refetchType: 'none' })
}
