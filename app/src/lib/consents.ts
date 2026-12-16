import type { ConsentItem, ConsentType } from '~/lib/api/types'

/** 약관 버전. 문서를 바꾸면 올리고, 서버에 이력이 남는다. */
export const CONSENT_VERSION = '2026-12'

export const CONSENTS: { type: ConsentType; label: string; required: boolean }[] = [
  { type: 'age14', label: '만 14세 이상이에요', required: true },
  { type: 'terms', label: '서비스 이용약관 동의', required: true },
  { type: 'privacy', label: '개인정보 수집·이용 동의', required: true },
  { type: 'marketing', label: '이벤트·혜택 알림 받기', required: false },
]

export function requiredAgreed(checked: Partial<Record<ConsentType, boolean>>): boolean {
  return CONSENTS.filter((c) => c.required).every((c) => checked[c.type])
}

export function toConsentItems(checked: Partial<Record<ConsentType, boolean>>): ConsentItem[] {
  return CONSENTS.map((c) => ({ type: c.type, version: CONSENT_VERSION, granted: !!checked[c.type] }))
}
