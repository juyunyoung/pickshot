import { useState, type FormEvent } from 'react'
import type { Character, House } from '~/lib/api/types'
import { errorMessage } from '~/lib/api/errors'
import type { PreparedImage } from '~/lib/image'
import type { CharacterInput } from '~/services/collection.service'
import { CoverPicker } from './collection'
import { Button, ErrorText, Input, Textarea } from './ui'

export function CharacterForm({
  character,
  houses,
  houseId: initialHouseId,
  onSubmit,
}: {
  character?: Character
  houses: House[]
  houseId?: string
  onSubmit: (input: CharacterInput) => Promise<void>
}) {
  const [houseId, setHouseId] = useState(character?.houseId ?? initialHouseId ?? houses[0]?.id ?? '')
  const [name, setName] = useState(character?.name ?? '')
  const [memo, setMemo] = useState(character?.memo ?? '')
  const [favorite, setFavorite] = useState(character?.favorite ?? false)
  const [cover, setCover] = useState<PreparedImage>()
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState<string | null>(null)

  async function submit(e: FormEvent) {
    e.preventDefault()
    if (!name.trim()) return setError('캐릭터 이름을 적어 주세요.')
    setBusy(true)
    setError(null)
    try {
      await onSubmit({ houseId, name: name.trim(), memo, favorite, cover })
    } catch (err) {
      setError(errorMessage(err))
      setBusy(false)
    }
  }

  return (
    <form onSubmit={submit} onChange={() => setError(null)} className="flex flex-col gap-5">
      <CoverPicker label="대표 사진" currentUrl={character?.coverUrl ?? null} value={cover} onChange={setCover} />
      <label className="flex flex-col gap-2 text-sm font-semibold">
        캐릭터 이름
        <Input maxLength={30} placeholder="최애 이름" value={name} onChange={(e) => setName(e.target.value)} />
      </label>
      <label className="flex flex-col gap-2 text-sm font-semibold">
        작품
        <select
          className="h-12 w-full rounded-2xl border border-ink/15 bg-white px-4 text-[15px] font-normal outline-none focus:border-brand-500"
          value={houseId}
          onChange={(e) => setHouseId(e.target.value)}
        >
          {houses.map((h) => (
            <option key={h.id} value={h.id}>
              {h.title}
            </option>
          ))}
        </select>
      </label>
      <label className="flex flex-col gap-2 text-sm font-semibold">
        메모 (선택)
        <Textarea maxLength={500} placeholder="성격이나 말투를 적어 두세요" value={memo} onChange={(e) => setMemo(e.target.value)} />
      </label>
      <label className="flex h-12 items-center justify-between rounded-2xl bg-white px-4 text-[15px]">
        최애로 표시하기
        <input
          type="checkbox"
          className="h-5 w-5 accent-brand-500"
          checked={favorite}
          onChange={(e) => setFavorite(e.target.checked)}
        />
      </label>
      <ErrorText>{error}</ErrorText>
      <Button type="submit" disabled={busy}>
        {busy ? '저장 중…' : '저장하기'}
      </Button>
    </form>
  )
}
