import { api } from '~/lib/api/client'
import type { AppConfig } from '~/lib/api/types'
import { isMock } from '~/lib/config'

export const appConfigService = {
  get(platform: string, version: string | undefined): Promise<AppConfig> {
    if (isMock) {
      return Promise.resolve({ minVersion: null, upgradeRequired: false, notice: null, features: {} })
    }
    return api<AppConfig>('/app/config', { auth: false, query: { platform, version } })
  },
}
