import type { Character, House, Photo } from '~/lib/api/types'
import { ApiError } from '~/lib/api/errors'
import type { PreparedImage } from '~/lib/image'
import type { CollectionService } from '../collection.service'

// 서버 없이 볼 때 쓰는 가짜 작품·친구·앨범. 용량이 작은 localStorage라 사진은 작은 사본만 남긴다.
const KEY = 'pickshot.mock.collection'
const PAGE = 30

type StoredCharacter = Omit<Character, 'rank'>

interface Db {
  houses: Omit<House, 'characterCount'>[]
  characters: StoredCharacter[]
  photos: Photo[]
}

function load(): Db {
  try {
    return JSON.parse(localStorage.getItem(KEY) ?? '') as Db
  } catch {
    return { houses: [], characters: [], photos: [] }
  }
}

function save(db: Db) {
  try {
    localStorage.setItem(KEY, JSON.stringify(db))
  } catch {
    throw new ApiError(507, 'mock_full', '미리보기 모드는 사진을 조금만 담을 수 있어요. 사진을 지우고 다시 해 주세요.')
  }
}

export function clearMockCollection() {
  localStorage.removeItem(KEY)
}

const delay = () => new Promise((r) => setTimeout(r, 120))
const now = () => new Date().toISOString()

function find<T extends { id: string }>(list: T[], id: string, name: string): T {
  const item = list.find((i) => i.id === id)
  if (!item) throw new ApiError(404, 'not_found', `${name} 찾을 수 없어요.`)
  return item
}

function toDataUrl(img: PreparedImage): Promise<string> {
  return new Promise((resolve, reject) => {
    const reader = new FileReader()
    reader.onload = () => resolve(reader.result as string)
    reader.onerror = () => reject(reader.error)
    reader.readAsDataURL(img.thumb)
  })
}

const toHouse = (db: Db, h: Db['houses'][number]): House => ({
  ...h,
  characterCount: db.characters.filter((c) => c.houseId === h.id).length,
})

const toCharacter = (db: Db, c: StoredCharacter): Character => ({
  ...c,
  rank: 1 + db.characters.filter((o) => o.affinity > c.affinity).length,
})

function removeCharacter(db: Db, id: string) {
  db.characters = db.characters.filter((c) => c.id !== id)
  db.photos = db.photos.filter((p) => p.characterId !== id)
}

export const mockCollection: CollectionService = {
  async listHouses() {
    await delay()
    const db = load()
    return db.houses.map((h) => toHouse(db, h)).reverse()
  },
  async getHouse(id) {
    await delay()
    const db = load()
    return toHouse(db, find(db.houses, id, '작품을'))
  },
  async createHouse({ title, memo, cover }) {
    await delay()
    const db = load()
    const house = {
      id: crypto.randomUUID(),
      title: title.trim(),
      memo: memo.trim() || null,
      coverUrl: cover ? await toDataUrl(cover) : null,
      createdAt: now(),
    }
    db.houses.push(house)
    save(db)
    return toHouse(db, house)
  },
  async updateHouse(id, { title, memo, cover }) {
    await delay()
    const db = load()
    const house = find(db.houses, id, '작품을')
    if (title !== undefined) house.title = title.trim()
    if (memo !== undefined) house.memo = memo.trim() || null
    if (cover) house.coverUrl = await toDataUrl(cover)
    save(db)
    return toHouse(db, house)
  },
  async deleteHouse(id) {
    await delay()
    const db = load()
    find(db.houses, id, '작품을')
    db.characters.filter((c) => c.houseId === id).forEach((c) => removeCharacter(db, c.id))
    db.houses = db.houses.filter((h) => h.id !== id)
    save(db)
  },

  async listCharacters(houseId) {
    await delay()
    const db = load()
    return db.characters
      .filter((c) => !houseId || c.houseId === houseId)
      .map((c) => toCharacter(db, c))
      .sort((a, b) => a.rank - b.rank)
  },
  async getCharacter(id) {
    await delay()
    const db = load()
    return toCharacter(db, find(db.characters, id, '캐릭터를'))
  },
  async createCharacter({ houseId, name, memo, favorite, cover }) {
    await delay()
    const db = load()
    find(db.houses, houseId, '작품을')
    const character: StoredCharacter = {
      id: crypto.randomUUID(),
      houseId,
      name: name.trim(),
      memo: memo.trim() || null,
      favorite,
      coverUrl: cover ? await toDataUrl(cover) : null,
      affinity: 0,
      photoCount: 0,
      createdAt: now(),
    }
    db.characters.push(character)
    save(db)
    return toCharacter(db, character)
  },
  async updateCharacter(id, { houseId, name, memo, favorite, cover }) {
    await delay()
    const db = load()
    const c = find(db.characters, id, '캐릭터를')
    if (houseId !== undefined) c.houseId = find(db.houses, houseId, '작품을').id
    if (name !== undefined) c.name = name.trim()
    if (memo !== undefined) c.memo = memo.trim() || null
    if (favorite !== undefined) c.favorite = favorite
    if (cover) c.coverUrl = await toDataUrl(cover)
    save(db)
    return toCharacter(db, c)
  },
  async deleteCharacter(id) {
    await delay()
    const db = load()
    find(db.characters, id, '캐릭터를')
    removeCharacter(db, id)
    save(db)
  },

  async listPhotos(characterId, cursor) {
    await delay()
    const all = load().photos.filter((p) => p.characterId === characterId)
    const start = Number(cursor ?? 0)
    const end = start + PAGE
    return { items: all.slice(start, end), nextCursor: end < all.length ? String(end) : null }
  },
  async recentPhotos() {
    await delay()
    return load().photos.slice(0, 6)
  },
  async getPhoto(characterId, photoId) {
    await delay()
    return find(
      load().photos.filter((p) => p.characterId === characterId),
      photoId,
      '사진을',
    )
  },
  async addPhoto(characterId, img) {
    const url = await toDataUrl(img)
    const db = load()
    const c = find(db.characters, characterId, '캐릭터를')
    const photo: Photo = {
      id: crypto.randomUUID(),
      characterId,
      source: 'upload',
      thumbUrl: url,
      imageUrl: url,
      width: img.width,
      height: img.height,
      createdAt: now(),
    }
    db.photos.unshift(photo)
    c.photoCount += 1
    c.affinity += 1
    save(db)
    return photo
  },
  async deletePhoto(characterId, photoId) {
    await delay()
    const db = load()
    find(db.photos, photoId, '사진을')
    db.photos = db.photos.filter((p) => p.id !== photoId)
    find(db.characters, characterId, '캐릭터를').photoCount -= 1
    save(db)
  },
}
