import { Capacitor } from '@capacitor/core'
import { FirebaseAuthentication } from '@capacitor-firebase/authentication'
import { initializeApp, getApps } from 'firebase/app'
import {
  FacebookAuthProvider,
  GoogleAuthProvider,
  OAuthProvider,
  browserLocalPersistence,
  browserPopupRedirectResolver,
  connectAuthEmulator,
  createUserWithEmailAndPassword,
  indexedDBLocalPersistence,
  initializeAuth,
  onIdTokenChanged,
  sendEmailVerification,
  sendPasswordResetEmail,
  signInWithCredential,
  signInWithCustomToken,
  signInWithEmailAndPassword,
  signInWithPopup,
  signOut,
  type Auth,
  type AuthCredential,
  type User,
} from 'firebase/auth'
import { config } from '~/lib/config'
import type { AuthAdapter, AuthUser, SocialProfile, SocialProvider } from './types'

function toAuthUser(u: User | null): AuthUser | null {
  if (!u) return null
  return {
    uid: u.uid,
    email: u.email,
    emailVerified: u.emailVerified,
    displayName: u.displayName,
    providerId: u.providerData[0]?.providerId ?? (u.uid.startsWith('kakao:') ? 'custom' : null),
  }
}

function createAuth(): Auth {
  const app = getApps()[0] ?? initializeApp(config.firebase)
  // 웹뷰: 팝업 resolver 없이 IndexedDB에 로그인 상태 저장
  // 웹: signInWithPopup에 resolver가 꼭 필요 (없으면 auth/argument-error)
  const native = Capacitor.isNativePlatform()
  const auth = initializeAuth(app, {
    persistence: native ? indexedDBLocalPersistence : browserLocalPersistence,
    popupRedirectResolver: native ? undefined : browserPopupRedirectResolver,
  })
  auth.languageCode = 'ko'
  if (config.authEmulatorUrl) {
    connectAuthEmulator(auth, config.authEmulatorUrl, { disableWarnings: true })
  }
  return auth
}

/** 네이티브: 플러그인으로 자격 증명만 받고 JS SDK로 로그인. 웹: 팝업. */
async function nativeCredential(provider: SocialProvider): Promise<{ credential: AuthCredential; profile: SocialProfile }> {
  switch (provider) {
    case 'google': {
      const r = await FirebaseAuthentication.signInWithGoogle({ skipNativeAuth: true })
      return {
        credential: GoogleAuthProvider.credential(r.credential?.idToken, r.credential?.accessToken),
        profile: {},
      }
    }
    case 'apple': {
      const r = await FirebaseAuthentication.signInWithApple({ skipNativeAuth: true })
      const cred = new OAuthProvider('apple.com').credential({
        idToken: r.credential?.idToken,
        rawNonce: r.credential?.nonce,
      })
      // 애플은 이름을 첫 로그인 때만 준다
      return {
        credential: cred,
        profile: {
          displayName: r.user?.displayName ?? undefined,
          givenName: r.additionalUserInfo?.profile?.given_name as string | undefined,
          familyName: r.additionalUserInfo?.profile?.family_name as string | undefined,
        },
      }
    }
    case 'facebook': {
      const r = await FirebaseAuthentication.signInWithFacebook({ skipNativeAuth: true })
      return { credential: FacebookAuthProvider.credential(r.credential?.accessToken ?? ''), profile: {} }
    }
  }
}

function webProvider(provider: SocialProvider) {
  switch (provider) {
    case 'google':
      return new GoogleAuthProvider()
    case 'apple': {
      const p = new OAuthProvider('apple.com')
      p.addScope('email')
      p.addScope('name')
      return p
    }
    case 'facebook':
      return new FacebookAuthProvider()
  }
}

export function createFirebaseAdapter(): AuthAdapter {
  const auth = createAuth()

  return {
    onChange(cb) {
      return onIdTokenChanged(auth, (u) => cb(toAuthUser(u)))
    },
    async getIdToken(forceRefresh) {
      return auth.currentUser ? auth.currentUser.getIdToken(forceRefresh) : null
    },
    async signInWithSocial(provider) {
      if (Capacitor.isNativePlatform()) {
        const { credential, profile } = await nativeCredential(provider)
        await signInWithCredential(auth, credential)
        return profile
      }
      const r = await signInWithPopup(auth, webProvider(provider))
      return { displayName: r.user.displayName ?? undefined }
    },
    async signInWithCustomToken(token) {
      await signInWithCustomToken(auth, token)
    },
    async signInWithEmail(email, password) {
      await signInWithEmailAndPassword(auth, email, password)
    },
    async signUpWithEmail(email, password) {
      const r = await createUserWithEmailAndPassword(auth, email, password)
      await sendEmailVerification(r.user)
    },
    async sendPasswordReset(email) {
      await sendPasswordResetEmail(auth, email)
    },
    async sendEmailVerification() {
      if (auth.currentUser) await sendEmailVerification(auth.currentUser)
    },
    async reloadUser() {
      if (!auth.currentUser) return null
      await auth.currentUser.reload()
      await auth.currentUser.getIdToken(true)
      return toAuthUser(auth.currentUser)
    },
    async signOut() {
      if (Capacitor.isNativePlatform()) {
        await FirebaseAuthentication.signOut().catch(() => undefined)
      }
      await signOut(auth)
    },
  }
}
