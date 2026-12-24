import { PageTitle } from './ui'

/** 아직 만들지 않은 기능 자리 */
export function EmptyTab({ title, ...rest }: { title: string; emoji: string; message: string }) {
  return (
    <>
      <PageTitle>{title}</PageTitle>
      <ComingSoon {...rest} />
    </>
  )
}

export function ComingSoon({ emoji, message }: { emoji: string; message: string }) {
  return (
    <div className="mt-16 flex flex-col items-center gap-3 text-center">
      <div className="text-5xl">{emoji}</div>
      <p className="text-[15px] text-ink/70">{message}</p>
      <span className="rounded-full bg-brand-100 px-3 py-1 text-xs text-brand-600">준비 중이에요</span>
    </div>
  )
}
