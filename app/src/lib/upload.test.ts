import { describe, expect, it, vi } from 'vitest'
import { uploadImage } from './upload'

const img = {
  image: new Blob(['원본'], { type: 'image/jpeg' }),
  thumb: new Blob(['작은'], { type: 'image/jpeg' }),
  width: 10,
  height: 10,
}

const ticket = {
  uploadId: 'abc',
  image: { url: 'https://storage/image', headers: { 'Content-Type': 'image/jpeg', 'x-goog-content-length-range': '0,9' } },
  thumb: { url: 'https://storage/thumb', headers: { 'Content-Type': 'image/jpeg' } },
}

const fakeFetch = (putStatus: number) =>
  vi.fn(async (url: RequestInfo | URL) =>
    String(url).endsWith('/uploads')
      ? new Response(JSON.stringify(ticket), { status: 200 })
      : new Response(null, { status: putStatus }),
  )

describe('uploadImage', () => {
  it('서버가 준 주소로 원본과 섬네일을, 받은 헤더만 붙여 올린다', async () => {
    const f = fakeFetch(200)
    await expect(uploadImage(img, f as typeof fetch)).resolves.toBe('abc')
    const calls = f.mock.calls as unknown as [string, RequestInit][]
    expect(calls).toHaveLength(3)
    expect(calls[1]).toEqual(['https://storage/image', { method: 'PUT', headers: ticket.image.headers, body: img.image }])
    expect(calls[2]).toEqual(['https://storage/thumb', { method: 'PUT', headers: ticket.thumb.headers, body: img.thumb }])
  })

  it('저장소가 거절하면 한국어로 알려 준다', async () => {
    await expect(uploadImage(img, fakeFetch(403) as typeof fetch)).rejects.toThrow('사진을 올리지 못했어요.')
  })
})
