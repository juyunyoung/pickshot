import { isMock } from '~/lib/config'
import { setTokenGetter } from '~/lib/api/client'
import { createFirebaseAdapter } from './firebase-adapter'
import { createMockAdapter } from './mock-adapter'
import type { AuthAdapter } from './types'

let adapter: AuthAdapter | null = null

/** 브라우저(웹뷰)에서만 만든다. */
export function getAuthAdapter(): AuthAdapter {
  if (!adapter) {
    adapter = isMock ? createMockAdapter() : createFirebaseAdapter()
    setTokenGetter((force) => adapter!.getIdToken(force))
  }
  return adapter
}

export * from './types'
