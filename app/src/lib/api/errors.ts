// 서버 오류 → 사용자에게 보여 줄 한국어. 기술 메시지는 노출하지 않는다.

export class ApiError extends Error {
  constructor(
    readonly status: number,
    readonly code: string,
    message: string,
  ) {
    super(message)
    this.name = 'ApiError'
  }
}

export const NETWORK_MESSAGE = '인터넷 연결을 확인해 주세요.'
export const UNKNOWN_MESSAGE = '잠시 문제가 생겼어요. 잠시 후 다시 시도해 주세요.'

/** 서버 오류 본문 { error: { code, message } } 을 ApiError로. 형식이 다르면 상태 코드로 문구를 정한다. */
export async function toApiError(res: Response): Promise<ApiError> {
  let code = 'unknown'
  let message: string | null = null
  try {
    const body = (await res.json()) as { error?: { code?: string; message?: string } }
    code = body.error?.code ?? code
    message = body.error?.message ?? null
  } catch {
    // 본문이 JSON이 아니면 상태 코드로 판단
  }
  if (res.status === 426) {
    return new ApiError(426, 'upgrade_required', message ?? '새 버전으로 업데이트해 주세요.')
  }
  if (!message) {
    message = res.status === 401 ? '로그인이 필요해요.' : UNKNOWN_MESSAGE
  }
  return new ApiError(res.status, code, message)
}

export function errorMessage(e: unknown): string {
  if (e instanceof ApiError) return e.message
  if (e instanceof Error && e.message && /[가-힣]/.test(e.message)) return e.message
  return UNKNOWN_MESSAGE
}
