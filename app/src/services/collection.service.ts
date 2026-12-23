import { api } from '~/lib/api/client'
import type { Character, House, Photo, PhotoPage } from '~/lib/api/types'
import { isMock } from '~/lib/config'
import type { PreparedImage } from '~/lib/image'
import { uploadImage } from '~/lib/upload'
import { mockCollection } from './mock/collection'

/** 보낸 값만 바뀐다. memo 는 빈 문자열이면 지워진다 */
export interface HouseInput {
  title: string
  memo: string
  cover?: PreparedImage
}

export interface CharacterInput {
  houseId: string
  name: string
  memo: string
  favorite: boolean
  cover?: PreparedImage
}

async function withCover<T extends { cover?: PreparedImage }>({ cover, ...rest }: T) {
  return cover ? { ...rest, coverUploadId: await uploadImage(cover) } : rest
}

const server = {
  listHouses: () => api<House[]>('/houses'),
  getHouse: (id: string) => api<House>(`/houses/${id}`),
  createHouse: async (input: HouseInput) => api<House>('/houses', { method: 'POST', body: await withCover(input) }),
  updateHouse: async (id: string, input: Partial<HouseInput>) =>
    api<House>(`/houses/${id}`, { method: 'PATCH', body: await withCover(input) }),
  deleteHouse: (id: string) => api<void>(`/houses/${id}`, { method: 'DELETE' }),

  /** 호감도 순위대로 */
  listCharacters: (houseId?: string) => api<Character[]>('/characters', { query: { houseId } }),
  getCharacter: (id: string) => api<Character>(`/characters/${id}`),
  createCharacter: async (input: CharacterInput) =>
    api<Character>('/characters', { method: 'POST', body: await withCover(input) }),
  updateCharacter: async (id: string, input: Partial<CharacterInput>) =>
    api<Character>(`/characters/${id}`, { method: 'PATCH', body: await withCover(input) }),
  deleteCharacter: (id: string) => api<void>(`/characters/${id}`, { method: 'DELETE' }),

  listPhotos: (characterId: string, cursor?: string) =>
    api<PhotoPage>(`/characters/${characterId}/photos`, { query: { cursor } }),
  recentPhotos: () => api<Photo[]>('/photos/recent'),
  getPhoto: (characterId: string, photoId: string) => api<Photo>(`/characters/${characterId}/photos/${photoId}`),
  addPhoto: async (characterId: string, img: PreparedImage) =>
    api<Photo>(`/characters/${characterId}/photos`, {
      method: 'POST',
      body: { uploadId: await uploadImage(img), width: img.width, height: img.height },
    }),
  deletePhoto: (characterId: string, photoId: string) =>
    api<void>(`/characters/${characterId}/photos/${photoId}`, { method: 'DELETE' }),
}

export type CollectionService = typeof server

export const collectionService: CollectionService = isMock ? mockCollection : server
