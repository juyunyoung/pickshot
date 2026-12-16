import { beforeEach, describe, expect, it, vi } from 'vitest'

vi.mock('~/lib/config', () => ({ isMock: true, config: { apiBaseUrl: 'http://x' } }))

const { userService } = await import('./user.service')

const user = { uid: 'u1', email: 'a@b.co', emailVerified: true, displayName: null, providerId: 'password' }

describe('userService (모의)', () => {
  beforeEach(() => localStorage.clear())

  it('첫 로그인이면 회원을 만들고 프로필 미완성', async () => {
    const me = await userService.ensureMe(user)
    expect(me.uid).toBe('u1')
    expect(me.profileCompleted).toBe(false)
  })

  it('닉네임을 저장하면 프로필 완성, 다시 불러와도 유지', async () => {
    await userService.ensureMe(user)
    await userService.upsertMe(user, { nickname: ' 픽샷 ', captionTheme: 'gag' })
    const me = await userService.ensureMe(user)
    expect(me.nickname).toBe('픽샷')
    expect(me.captionTheme).toBe('gag')
    expect(me.profileCompleted).toBe(true)
  })

  it('탈퇴하면 다시 처음부터', async () => {
    await userService.upsertMe(user, { nickname: '픽샷' })
    await userService.deleteMe(user)
    expect((await userService.ensureMe(user)).profileCompleted).toBe(false)
  })
})
