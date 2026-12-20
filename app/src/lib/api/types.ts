// 서버 응답 타입 (server/ DTO와 맞춘다. 나중에 OpenAPI에서 생성한 types.gen.ts 로 교체)

export type CaptionTheme = 'europe' | 'gag' | 'oriental' | 'plain' | 'manga'

export interface Me {
  uid: string
  email: string | null
  emailVerified: boolean
  nickname: string | null
  displayName: string | null
  locale: string | null
  captionTheme: CaptionTheme
  providers: string[]
  profileCompleted: boolean
}

export interface UpsertMeRequest {
  nickname?: string
  displayName?: string
  givenName?: string
  familyName?: string
  locale?: string
  captionTheme?: CaptionTheme
}

export type ConsentType = 'terms' | 'privacy' | 'age14' | 'marketing'

export interface ConsentItem {
  type: ConsentType
  version: string
  granted: boolean
}

export interface AppConfig {
  minVersion: string | null
  upgradeRequired: boolean
  notice: string | null
  features: Record<string, boolean>
}
