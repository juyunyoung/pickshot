import type { AuthAdapter, AuthUser } from './types'

// Firebase 없이 화면을 볼 때 쓰는 가짜 로그인. 브라우저 localStorage에 저장.
const KEY = 'pickshot.mock.user'

export function createMockAdapter(): AuthAdapter {
  const listeners = new Set<(u: AuthUser | null) => void>()
  let current: AuthUser | null = load()

  function load(): AuthUser | null {
    try {
      const raw = localStorage.getItem(KEY)
      return raw ? (JSON.parse(raw) as AuthUser) : null
    } catch {
      return null
    }
  }

  function set(u: AuthUser | null) {
    current = u
    if (u) localStorage.setItem(KEY, JSON.stringify(u))
    else localStorage.removeItem(KEY)
    listeners.forEach((l) => l(u))
  }

  const signIn = async (providerId: string, email: string | null) => {
    set({ uid: `mock-${providerId}`, email, emailVerified: true, displayName: '테스트', providerId })
  }

  return {
    onChange(cb) {
      listeners.add(cb)
      queueMicrotask(() => cb(current))
      return () => listeners.delete(cb)
    },
    async getIdToken() {
      return current ? `mock-token-${current.uid}` : null
    },
    async signInWithSocial(provider) {
      await signIn(`${provider}.com`, `${provider}@example.com`)
      return {}
    },
    async signInWithCustomToken() {
      await signIn('custom', null)
    },
    async signInWithEmail(email) {
      await signIn('password', email)
    },
    async signUpWithEmail(email) {
      await signIn('password', email)
    },
    async sendPasswordReset() {},
    async sendEmailVerification() {},
    async reloadUser() {
      return current
    },
    async signOut() {
      set(null)
    },
  }
}
