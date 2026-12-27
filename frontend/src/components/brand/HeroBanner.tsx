import { LogoMark } from './Logo'

/** Large brand banner at the top of the overview. */
export function HeroBanner() {
  return (
    <section
      aria-label="Über die Plattform"
      className="relative mb-6 overflow-hidden rounded-3xl bg-slate-900 px-6 py-7 text-left shadow-lg sm:px-10 sm:py-9"
    >
      <div
        aria-hidden="true"
        className="absolute -right-16 -top-24 h-72 w-72 rounded-full bg-indigo-500/40 blur-3xl"
      />
      <div
        aria-hidden="true"
        className="absolute -bottom-28 left-1/3 h-72 w-72 rounded-full bg-cyan-400/20 blur-3xl"
      />
      <div
        aria-hidden="true"
        className="absolute inset-0 bg-[radial-gradient(rgba(255,255,255,0.07)_1px,transparent_1px)] [background-size:22px_22px]"
      />
      <div className="relative flex flex-col gap-6 md:flex-row md:items-center md:justify-between">
        <div className="flex min-w-0 flex-col gap-4 sm:flex-row sm:items-center sm:gap-6">
          <LogoMark size={80} />
          <div className="min-w-0">
            <p className="break-words bg-gradient-to-r from-white via-indigo-100 to-cyan-200 bg-clip-text text-2xl font-extrabold leading-tight tracking-tight text-transparent sm:text-4xl">
              Versicherungsplattform
            </p>
            <p className="mt-2 max-w-md text-sm text-slate-300 sm:text-base">
              Schäden, Policen und Abrechnung in einem modularen System, von der Schadenmeldung bis
              zur Auszahlung.
            </p>
          </div>
        </div>
        <div className="shrink-0 rounded-2xl bg-white/5 px-5 py-4 ring-1 ring-inset ring-white/15 backdrop-blur">
          <p className="text-[0.7rem] font-semibold uppercase tracking-[0.16em] text-slate-400">
            Entwickelt von
          </p>
          <p className="mt-1 text-2xl font-extrabold tracking-tight text-white">Hunar Karim</p>
          <p className="mt-2 inline-flex rounded-full bg-gradient-to-r from-indigo-500 to-violet-500 px-3 py-1 text-xs font-semibold text-white shadow">
            Owner &amp; Lead Developer
          </p>
        </div>
      </div>
    </section>
  )
}
