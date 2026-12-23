import type { ConsentItem, Me, UpsertMeRequest } from '~/lib/api/types'
import { ApiError } from '~/lib/api/errors'
import { clearMockCollection } from './collection'

// 서버 없이 화면을 볼 때 쓰는 가짜 서버 (localStorage). 서버 규칙을 단순하게 흉내 낸다.
const KEY = 'pickshot.mock.db'

interface Db {
  users: Record<string, Me>
  consents: Record<string, ConsentItem[]>
}

function load(): Db {
  try {
    return JSON.parse(localStorage.getItem(KEY) ?? '') as Db
  } catch {
    return { users: {}, consents: {} }
  }
}

function save(db: Db) {
  localStorage.setItem(KEY, JSON.stringify(db))
}

const delay = () => new Promise((r) => setTimeout(r, 150))

export const mockServer = {
  async getMe(uid: string): Promise<Me> {
    await delay()
    const me = load().users[uid]
    if (!me) throw new ApiError(404, 'user_not_found', '회원 정보가 없어요.')
    return me
  },
  async upsertMe(uid: string, email: string | null, req: UpsertMeRequest): Promise<Me> {
    await delay()
    const db = load()
    const prev = db.users[uid]
    const nickname = req.nickname?.trim() || prev?.nickname || null
    const me: Me = {
      uid,
      email,
      emailVerified: true,
      nickname,
      displayName: req.displayName ?? prev?.displayName ?? null,
      locale: req.locale ?? prev?.locale ?? 'ko',
      captionTheme: req.captionTheme ?? prev?.captionTheme ?? 'plain',
      providers: prev?.providers ?? ['mock'],
      profileCompleted: !!nickname,
    }
    db.users[uid] = me
    save(db)
    return me
  },
  async deleteMe(uid: string) {
    await delay()
    const db = load()
    delete db.users[uid]
    delete db.consents[uid]
    save(db)
    clearMockCollection()
  },
  async recordConsents(uid: string, items: ConsentItem[]) {
    await delay()
    const db = load()
    db.consents[uid] = [...(db.consents[uid] ?? []), ...items]
    save(db)
  },
}
