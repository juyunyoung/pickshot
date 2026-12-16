const EMAIL = /^[^\s@]+@[^\s@]+\.[^\s@]+$/

/** 이메일 폼 검사. 문제 없으면 null. password=null 이면 비밀번호는 안 본다. */
export function validateEmailForm(email: string, password: string | null): string | null {
  if (!EMAIL.test(email.trim())) return '이메일 형식을 확인해 주세요.'
  if (password !== null && password.length < 8) return '비밀번호는 8자 이상으로 적어 주세요.'
  return null
}

/** 닉네임: 앞뒤 공백 제외 1~20자 (서버 규칙과 같게) */
export function validateNickname(nickname: string): string | null {
  const n = nickname.trim()
  if (n.length === 0) return '닉네임을 적어 주세요.'
  if ([...n].length > 20) return '닉네임은 20자까지 쓸 수 있어요.'
  return null
}
