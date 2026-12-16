export function EmptyTab({ title, emoji, message, stage }: { title: string; emoji: string; message: string; stage: string }) {
  return (
    <>
      <header className="flex h-14 items-center">
        <h1 className="text-lg font-bold">{title}</h1>
      </header>
      <div className="mt-16 flex flex-col items-center gap-3 text-center">
        <div className="text-5xl">{emoji}</div>
        <p className="text-[15px] text-ink/70">{message}</p>
        <span className="rounded-full bg-brand-100 px-3 py-1 text-xs text-brand-600">{stage}에 열려요</span>
      </div>
    </>
  )
}
