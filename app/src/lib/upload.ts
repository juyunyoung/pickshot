import { api } from '~/lib/api/client'
import { ApiError, NETWORK_MESSAGE } from '~/lib/api/errors'
import type { UploadTarget, UploadTicket } from '~/lib/api/types'
import type { PreparedImage } from '~/lib/image'

/** 서명 URL을 받아 사진과 섬네일을 저장소에 바로 올리고 uploadId 를 돌려준다. 저장 API에 넘겨야 확정된다. */
export async function uploadImage(img: PreparedImage, fetchImpl: typeof fetch = fetch): Promise<string> {
  const ticket = await api<UploadTicket>(
    '/uploads',
    { method: 'POST', body: { contentType: img.image.type, size: img.image.size } },
    fetchImpl,
  )
  await Promise.all([put(ticket.image, img.image, fetchImpl), put(ticket.thumb, img.thumb, fetchImpl)])
  return ticket.uploadId
}

async function put(target: UploadTarget, body: Blob, fetchImpl: typeof fetch) {
  let res: Response
  try {
    res = await fetchImpl(target.url, { method: 'PUT', headers: target.headers, body })
  } catch {
    throw new ApiError(0, 'network', NETWORK_MESSAGE)
  }
  if (!res.ok) throw new ApiError(res.status, 'upload_failed', '사진을 올리지 못했어요. 다시 시도해 주세요.')
}
