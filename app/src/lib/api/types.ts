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

/** 친구 집 (최애 작품) */
export interface House {
  id: string
  title: string
  memo: string | null
  coverUrl: string | null
  characterCount: number
  createdAt: string
}

/** 친구 (캐릭터). rank 는 전체 친구 중 호감도 순위 */
export interface Character {
  id: string
  houseId: string
  name: string
  memo: string | null
  coverUrl: string | null
  favorite: boolean
  affinity: number
  photoCount: number
  rank: number
  createdAt: string
}

export type PhotoSource = 'upload' | 'frame_shot' | 'composite'

/** 앨범 사진. imageUrl 은 한 장 조회에서만 온다 */
export interface Photo {
  id: string
  characterId: string
  source: PhotoSource
  thumbUrl: string
  imageUrl: string | null
  width: number
  height: number
  createdAt: string
}

export interface PhotoPage {
  items: Photo[]
  nextCursor: string | null
}

export interface UploadTarget {
  url: string
  headers: Record<string, string>
}

export interface UploadTicket {
  uploadId: string
  image: UploadTarget
  thumb: UploadTarget
}
