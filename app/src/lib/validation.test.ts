import { describe, expect, it } from 'vitest'
import { requiredAgreed, toConsentItems } from './consents'
import { validateEmailForm, validateNickname } from './validation'

describe('검사', () => {
  it('이메일·비밀번호', () => {
    expect(validateEmailForm('a@b.co', '12345678')).toBeNull()
    expect(validateEmailForm('ab.co', '12345678')).toMatch(/이메일/)
    expect(validateEmailForm('a@b.co', '1234')).toMatch(/8자/)
    expect(validateEmailForm('a@b.co', null)).toBeNull()
  })

  it('닉네임', () => {
    expect(validateNickname('  ')).toMatch(/적어/)
    expect(validateNickname('가'.repeat(21))).toMatch(/20자/)
    expect(validateNickname(' 픽샷 ')).toBeNull()
  })

  it('필수 약관', () => {
    expect(requiredAgreed({ age14: true, terms: true })).toBe(false)
    expect(requiredAgreed({ age14: true, terms: true, privacy: true })).toBe(true)
    const items = toConsentItems({ age14: true, terms: true, privacy: true })
    expect(items.find((i) => i.type === 'marketing')?.granted).toBe(false)
    expect(items).toHaveLength(4)
  })
})
