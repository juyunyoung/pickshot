import { createContext, useContext, useEffect, useState, type ReactNode } from 'react'
import { useQuery, useQueryClient } from '@tanstack/react-query'
import type { Me } from '~/lib/api/types'
import { getAuthAdapter, type AuthAdapter, type AuthUser } from '~/lib/auth'
import { userService } from '~/services/user.service'

type Status = 'loading' | 'signedOut' | 'signedIn'

interface AuthState {
  status: Status
  user: AuthUser | null
  adapter: AuthAdapter | null
}

const AuthContext = createContext<AuthState>({ status: 'loading', user: null, adapter: null })

export function AuthProvider({ children }: { children: ReactNode }) {
  const [state, setState] = useState<AuthState>({ status: 'loading', user: null, adapter: null })
  const queryClient = useQueryClient()

  useEffect(() => {
    const adapter = getAuthAdapter()
    return adapter.onChange((user) => {
      setState({ status: user ? 'signedIn' : 'signedOut', user, adapter })
      if (!user) queryClient.clear()
    })
  }, [queryClient])

  return <AuthContext.Provider value={state}>{children}</AuthContext.Provider>
}

export function useAuth() {
  return useContext(AuthContext)
}

export const meQueryKey = (uid: string | undefined) => ['me', uid] as const

/** 로그인한 사용자의 서버 회원 정보 (없으면 만든다) */
export function useMe() {
  const { user } = useAuth()
  return useQuery<Me>({
    queryKey: meQueryKey(user?.uid),
    queryFn: () => userService.ensureMe(user!),
    enabled: !!user,
    staleTime: 5 * 60_000,
  })
}
