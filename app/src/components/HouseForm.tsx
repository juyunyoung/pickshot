import { useState, type FormEvent } from 'react'
import type { House } from '~/lib/api/types'
import { errorMessage } from '~/lib/api/errors'
import type { PreparedImage } from '~/lib/image'
import type { HouseInput } from '~/services/collection.service'
import { CoverPicker } from './collection'
import { Button, ErrorText, Input, Textarea } from './ui'

export function HouseForm({ house, onSubmit }: { house?: House; onSubmit: (input: HouseInput) => Promise<void> }) {
  const [title, setTitle] = useState(house?.title ?? '')
  const [memo, setMemo] = useState(house?.memo ?? '')
  const [cover, setCover] = useState<PreparedImage>()
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState<string | null>(null)

  async function submit(e: FormEvent) {
    e.preventDefault()
    if (!title.trim()) return setError('작품 제목을 적어 주세요.')
    setBusy(true)
    setError(null)
    try {
      await onSubmit({ title: title.trim(), memo, cover })
    } catch (err) {
      setError(errorMessage(err))
      setBusy(false)
    }
  }

  return (
    <form onSubmit={submit} onChange={() => setError(null)} className="flex flex-col gap-5">
      <CoverPicker label="대표 이미지" currentUrl={house?.coverUrl ?? null} value={cover} onChange={setCover} />
      <label className="flex flex-col gap-2 text-sm font-semibold">
        작품 제목
        <Input maxLength={50} placeholder="내가 좋아하는 작품" value={title} onChange={(e) => setTitle(e.target.value)} />
      </label>
      <label className="flex flex-col gap-2 text-sm font-semibold">
        메모 (선택)
        <Textarea maxLength={500} placeholder="왜 좋아하는지, 어디까지 봤는지" value={memo} onChange={(e) => setMemo(e.target.value)} />
      </label>
      <ErrorText>{error}</ErrorText>
      <Button type="submit" disabled={busy}>
        {busy ? '저장 중…' : '저장하기'}
      </Button>
    </form>
  )
}
