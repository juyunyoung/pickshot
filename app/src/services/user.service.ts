import { api } from '~/lib/api/client'
import { ApiError } from '~/lib/api/errors'
import type { ConsentItem, Me, UpsertMeRequest } from '~/lib/api/types'
import { isMock } from '~/lib/config'
import type { AuthUser } from '~/lib/auth/types'
import { mockServer } from './mock/store'

export const userService = {
  getMe(user: AuthUser): Promise<Me> {
    if (isMock) return mockServer.getMe(user.uid)
    return api<Me>('/users/me')
  },

  upsertMe(user: AuthUser, req: UpsertMeRequest): Promise<Me> {
    if (isMock) return mockServer.upsertMe(user.uid, user.email, req)
    return api<Me>('/users/me', { method: 'PUT', body: req })
  },

  /** 내 정보. 서버에 아직 없으면(첫 로그인) 만든다. */
  async ensureMe(user: AuthUser, profile: UpsertMeRequest = {}): Promise<Me> {
    try {
      const me = await userService.getMe(user)
      if (Object.keys(profile).length === 0) return me
    } catch (e) {
      if (!(e instanceof ApiError && e.code === 'user_not_found')) throw e
    }
    return userService.upsertMe(user, { locale: 'ko', ...profile })
  },

  deleteMe(user: AuthUser): Promise<void> {
    if (isMock) return mockServer.deleteMe(user.uid)
    return api<void>('/users/me', { method: 'DELETE' })
  },

  recordConsents(user: AuthUser, items: ConsentItem[]): Promise<void> {
    if (isMock) return mockServer.recordConsents(user.uid, items)
    return api<void>('/users/me/consents', { method: 'POST', body: { items } })
  },
}
