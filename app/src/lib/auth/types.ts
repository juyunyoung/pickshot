export type SocialProvider = 'google' | 'apple' | 'facebook'

export interface AuthUser {
  uid: string
  email: string | null
  emailVerified: boolean
  displayName: string | null
  /** password | google.com | apple.com | facebook.com | custom(카카오) */
  providerId: string | null
}

/** 로그인 구현 (실제 Firebase / 가짜). 화면은 이 인터페이스만 쓴다. */
export interface AuthAdapter {
  onChange(cb: (user: AuthUser | null) => void): () => void
  getIdToken(forceRefresh: boolean): Promise<string | null>
  signInWithSocial(provider: SocialProvider): Promise<SocialProfile>
  signInWithCustomToken(token: string): Promise<void>
  signInWithEmail(email: string, password: string): Promise<void>
  signUpWithEmail(email: string, password: string): Promise<void>
  sendPasswordReset(email: string): Promise<void>
  sendEmailVerification(): Promise<void>
  reloadUser(): Promise<AuthUser | null>
  signOut(): Promise<void>
}

/** SNS가 첫 로그인 때만 주는 이름 등 (애플). 서버 PUT /users/me 로 보낸다. */
export interface SocialProfile {
  displayName?: string
  givenName?: string
  familyName?: string
}
