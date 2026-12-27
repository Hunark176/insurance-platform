import { LogoMark } from './Logo'

/** Credit card: who built and owns the platform. */
export function DevelopedBy() {
  return (
    <div className="rounded-2xl bg-gradient-to-br from-indigo-500/70 via-violet-500/50 to-cyan-400/60 p-px">
      <div className="flex items-center gap-3 rounded-[15px] bg-slate-900 px-4 py-3.5">
        <LogoMark size={36} />
        <div className="min-w-0 text-left">
          <p className="text-[0.65rem] font-semibold uppercase tracking-[0.14em] text-slate-400">
            Entwickelt von
          </p>
          <p className="truncate text-sm font-bold leading-tight text-white">Hunar Karim</p>
          <p className="mt-1 inline-flex rounded-full bg-indigo-500/20 px-2 py-0.5 text-[0.65rem] font-semibold text-indigo-200 ring-1 ring-inset ring-indigo-400/30">
            Owner &amp; Lead Developer
          </p>
        </div>
      </div>
    </div>
  )
}
