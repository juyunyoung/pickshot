import type { CaptionTheme } from '~/lib/api/types'

/** 포켓북 벽·한 줄 문장 테마 5종 (PRD F-17) */
export const CAPTION_THEMES: { key: CaptionTheme; label: string; emoji: string; sample: string }[] = [
  { key: 'europe', label: '유럽풍', emoji: '🏛️', sample: '오후의 햇살이 머문 자리' },
  { key: 'gag', label: '개그', emoji: '🤣', sample: '오늘도 귀여움 과다 섭취' },
  { key: 'oriental', label: '동양식', emoji: '🏮', sample: '바람이 머물다 간 오후' },
  { key: 'plain', label: '소박', emoji: '🌿', sample: '그냥, 좋았던 하루' },
  { key: 'manga', label: '만화', emoji: '💬', sample: '(캐릭터 말투로 한마디)' },
]
