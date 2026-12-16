import { beforeEach, describe, expect, it, vi } from 'vitest'
import { api, setTokenGetter } from './client'
import { ApiError } from './errors'

const json = (status: number, body: unknown) =>
  new Response(JSON.stringify(body), { status, headers: { 'Content-Type': 'application/json' } })

describe('api', () => {
  beforeEach(() => {
    setTokenGetter(async (force) => (force ? 'fresh' : 'stale'))
  })

  it('ID 토큰을 붙여 보낸다', async () => {
    const fetchMock = vi.fn().mockResolvedValue(json(200, { ok: true }))
    await api('/users/me', {}, fetchMock)
    expect(fetchMock.mock.calls[0][1].headers.Authorization).toBe('Bearer stale')
  })

  it('401이면 토큰을 새로 받아 한 번만 다시 시도한다', async () => {
    const fetchMock = vi
      .fn()
      .mockResolvedValueOnce(json(401, { error: { code: 'invalid_token', message: '만료' } }))
      .mockResolvedValueOnce(json(200, { nickname: '픽샷' }))
    const res = await api<{ nickname: string }>('/users/me', {}, fetchMock)
    expect(res.nickname).toBe('픽샷')
    expect(fetchMock).toHaveBeenCalledTimes(2)
    expect(fetchMock.mock.calls[1][1].headers.Authorization).toBe('Bearer fresh')
  })

  it('공개 API는 토큰을 붙이지 않는다', async () => {
    const fetchMock = vi.fn().mockResolvedValue(json(200, {}))
    await api('/app/config', { auth: false, query: { platform: 'ios', version: undefined } }, fetchMock)
    expect(fetchMock.mock.calls[0][1].headers.Authorization).toBeUndefined()
    expect(String(fetchMock.mock.calls[0][0])).toMatch(/\/app\/config\?platform=ios$/)
  })

  it('서버 오류는 한국어 메시지를 가진 ApiError', async () => {
    const fetchMock = vi.fn().mockResolvedValue(json(404, { error: { code: 'user_not_found', message: '회원 정보가 없어요.' } }))
    await expect(api('/users/me', {}, fetchMock)).rejects.toMatchObject({
      status: 404,
      code: 'user_not_found',
      message: '회원 정보가 없어요.',
    })
  })

  it('네트워크 오류는 연결 확인 문구', async () => {
    const fetchMock = vi.fn().mockRejectedValue(new TypeError('Failed to fetch'))
    const err = (await api('/users/me', {}, fetchMock).catch((e: unknown) => e)) as ApiError
    expect(err).toBeInstanceOf(ApiError)
    expect(err.message).toBe('인터넷 연결을 확인해 주세요.')
  })

  it('204는 본문 없이 끝난다', async () => {
    const fetchMock = vi.fn().mockResolvedValue(new Response(null, { status: 204 }))
    await expect(api('/users/me', { method: 'DELETE' }, fetchMock)).resolves.toBeUndefined()
  })

  it('426은 업데이트 필요', async () => {
    const fetchMock = vi.fn().mockResolvedValue(new Response('', { status: 426 }))
    await expect(api('/users/me', {}, fetchMock)).rejects.toMatchObject({ code: 'upgrade_required' })
  })
})
