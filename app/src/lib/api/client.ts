import { config } from '~/lib/config'
import { ApiError, NETWORK_MESSAGE, toApiError } from './errors'

/** 서버 호출에 붙일 ID 토큰을 주는 함수. auth 모듈이 등록한다. */
export type TokenGetter = (forceRefresh: boolean) => Promise<string | null>

let getToken: TokenGetter = async () => null

export function setTokenGetter(fn: TokenGetter) {
  getToken = fn
}

interface RequestOptions {
  method?: 'GET' | 'POST' | 'PUT' | 'PATCH' | 'DELETE'
  body?: unknown
  auth?: boolean
  query?: Record<string, string | undefined>
}

/**
 * 서버 API 호출.
 * - Authorization: Bearer <Firebase ID token>
 * - 401이면 토큰을 새로 받아 한 번만 다시 시도
 * - 오류는 ApiError(한국어 메시지)로
 */
export async function api<T>(path: string, opts: RequestOptions = {}, fetchImpl: typeof fetch = fetch): Promise<T> {
  const { method = 'GET', body, auth = true, query } = opts
  const url = new URL(config.apiBaseUrl + path)
  for (const [k, v] of Object.entries(query ?? {})) {
    if (v !== undefined) url.searchParams.set(k, v)
  }

  const send = async (forceRefresh: boolean) => {
    const headers: Record<string, string> = {}
    if (body !== undefined) headers['Content-Type'] = 'application/json'
    if (auth) {
      const token = await getToken(forceRefresh)
      if (token) headers.Authorization = `Bearer ${token}`
    }
    try {
      return await fetchImpl(url, {
        method,
        headers,
        body: body === undefined ? undefined : JSON.stringify(body),
      })
    } catch {
      throw new ApiError(0, 'network', NETWORK_MESSAGE)
    }
  }

  let res = await send(false)
  if (res.status === 401 && auth) {
    res = await send(true)
  }
  if (!res.ok) {
    throw await toApiError(res)
  }
  if (res.status === 204) {
    return undefined as T
  }
  return (await res.json()) as T
}
