import { useEffect, useRef, useState, type ReactNode } from 'react'
import { Link } from '@tanstack/react-router'
import type { Character, House } from '~/lib/api/types'
import { errorMessage } from '~/lib/api/errors'
import { prepareImage, type PreparedImage } from '~/lib/image'
import { ErrorText } from './ui'

/** 사진이 없으면 이름 첫 글자를 보여 준다 */
export function Cover({ url, name, className = '' }: { url: string | null; name: string; className?: string }) {
  return (
    <div className={`flex shrink-0 items-center justify-center overflow-hidden bg-brand-100 ${className}`}>
      {url ? (
        <img src={url} alt="" className="h-full w-full object-cover" />
      ) : (
        <span className="text-2xl font-bold text-brand-600">{[...name][0]}</span>
      )}
    </div>
  )
}

export function HouseCard({ house }: { house: House }) {
  return (
    <Link
      to="/house/$houseId"
      params={{ houseId: house.id }}
      className="block overflow-hidden rounded-2xl bg-white active:opacity-80"
    >
      <Cover url={house.coverUrl} name={house.title} className="aspect-[4/3] w-full" />
      <div className="p-3">
        <p className="truncate text-[15px] font-semibold">{house.title}</p>
        <p className="mt-0.5 text-xs text-ink/60">친구 {house.characterCount}명</p>
      </div>
    </Link>
  )
}

/** 캐릭터 한 줄: 순위 · 사진 · 이름 · 호감도 */
export function CharacterRow({ character: c }: { character: Character }) {
  return (
    <Link
      to="/character/$characterId"
      params={{ characterId: c.id }}
      className="flex items-center gap-3 rounded-2xl bg-white p-3 active:opacity-80"
    >
      <span className="w-6 shrink-0 text-center text-sm font-bold text-brand-600" aria-label={`${c.rank}위`}>
        {c.rank}
      </span>
      <Cover url={c.coverUrl} name={c.name} className="h-12 w-12 rounded-full" />
      <div className="min-w-0 flex-1">
        <p className="truncate text-[15px] font-semibold">
          {c.name}
          {c.favorite && <span className="ml-1.5 text-xs font-semibold text-brand-600">최애</span>}
        </p>
        <p className="text-xs text-ink/60">사진 {c.photoCount}장</p>
      </div>
      <span className="shrink-0 text-sm text-ink/70">호감도 {c.affinity}</span>
    </Link>
  )
}

export function EmptyNote({ emoji, children }: { emoji: string; children: ReactNode }) {
  return (
    <div className="flex flex-col items-center gap-3 py-12 text-center">
      <div className="text-5xl">{emoji}</div>
      <p className="text-[15px] text-ink/70">{children}</p>
    </div>
  )
}

/** 대표 이미지 고르기. 고르면 바로 미리 보여 주고, 저장할 때 올린다. */
export function CoverPicker({
  label,
  currentUrl,
  value,
  onChange,
}: {
  label: string
  currentUrl: string | null
  value: PreparedImage | undefined
  onChange: (img: PreparedImage) => void
}) {
  const input = useRef<HTMLInputElement>(null)
  const [error, setError] = useState<string | null>(null)
  const [preview, setPreview] = useState<string | null>(null)

  useEffect(() => {
    if (!value) return
    const url = URL.createObjectURL(value.thumb)
    setPreview(url)
    return () => URL.revokeObjectURL(url)
  }, [value])

  async function pick(file: File | undefined) {
    if (!file) return
    setError(null)
    try {
      onChange(await prepareImage(file))
    } catch (e) {
      setError(errorMessage(e))
    }
  }

  const shown = preview ?? currentUrl
  return (
    <div>
      <button
        type="button"
        onClick={() => input.current?.click()}
        className="flex h-40 w-40 flex-col items-center justify-center gap-1 overflow-hidden rounded-2xl border border-dashed border-ink/25 bg-white text-sm text-ink/60 active:bg-ink/5"
        aria-label={shown ? `${label} 바꾸기` : `${label} 고르기`}
      >
        {shown ? (
          <img src={shown} alt="" className="h-full w-full object-cover" />
        ) : (
          <>
            <span className="text-3xl">🖼️</span>
            {label}
          </>
        )}
      </button>
      <input
        ref={input}
        type="file"
        accept="image/*"
        aria-label={label}
        className="hidden"
        onChange={(e) => {
          void pick(e.target.files?.[0])
          e.target.value = ''
        }}
      />
      <p className="mt-2 text-xs text-ink/60">내가 가진 사진만 올려 주세요. 나만 볼 수 있어요.</p>
      <ErrorText>{error}</ErrorText>
    </div>
  )
}
