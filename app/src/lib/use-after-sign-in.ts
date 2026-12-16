import { useNavigate } from '@tanstack/react-router'
import { useQueryClient } from '@tanstack/react-query'
import { getAuthAdapter, type SocialProfile } from '~/lib/auth'
import { meQueryKey } from '~/lib/auth-context'
import { userService } from '~/services/user.service'

/** 로그인 직후: 서버 회원 문서 생성·갱신 → 프로필이 없으면 약관부터, 있으면 홈으로 */
export function useAfterSignIn() {
  const navigate = useNavigate()
  const queryClient = useQueryClient()

  return async (profile: SocialProfile = {}) => {
    const user = await getAuthAdapter().reloadUser()
    if (!user) return
    const clean = Object.fromEntries(Object.entries(profile).filter(([, v]) => !!v))
    const me = await userService.ensureMe(user, clean)
    queryClient.setQueryData(meQueryKey(user.uid), me)
    await navigate({ to: me.profileCompleted ? '/home' : '/auth/terms', replace: true })
  }
}
