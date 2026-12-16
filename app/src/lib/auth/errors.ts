// Firebase 인증 오류 코드 → 한국어
const MESSAGES: Record<string, string> = {
  'auth/invalid-email': '이메일 형식을 확인해 주세요.',
  'auth/invalid-credential': '이메일 또는 비밀번호가 맞지 않아요.',
  'auth/wrong-password': '이메일 또는 비밀번호가 맞지 않아요.',
  'auth/user-not-found': '이메일 또는 비밀번호가 맞지 않아요.',
  'auth/email-already-in-use': '이미 가입된 이메일이에요. 로그인해 주세요.',
  'auth/weak-password': '비밀번호는 8자 이상으로 만들어 주세요.',
  'auth/too-many-requests': '시도가 너무 많아요. 잠시 후 다시 해 주세요.',
  'auth/network-request-failed': '인터넷 연결을 확인해 주세요.',
  'auth/popup-closed-by-user': '로그인을 취소했어요.',
  'auth/account-exists-with-different-credential': '이미 다른 방법으로 가입된 이메일이에요. 처음 가입한 방법으로 로그인해 주세요.',
}

export function authErrorMessage(e: unknown): string | null {
  const code = (e as { code?: string } | null)?.code
  if (!code) return null
  return MESSAGES[code] ?? null
}

/** 사용자가 로그인 창을 닫은 경우 (오류 문구를 띄우지 않음) */
export function isCancelled(e: unknown): boolean {
  const code = (e as { code?: string } | null)?.code ?? ''
  const msg = (e as { message?: string } | null)?.message ?? ''
  return code === 'auth/popup-closed-by-user' || code === 'auth/cancelled-popup-request' || /cancel/i.test(msg)
}
