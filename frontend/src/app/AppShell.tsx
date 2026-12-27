import { useState, type ReactNode } from 'react'
import { Menu, ShieldCheck, X } from 'lucide-react'
import { UserMenu } from '@/features/auth/UserMenu'
import { useAuth } from '@/features/auth/useAuth'
import { NAV_ITEMS, canOpen, type ViewId } from './navigation'

interface AppShellProps {
  view: ViewId
  onNavigate: (view: ViewId) => void
  onLoginClick: () => void
  children: ReactNode
}

export function AppShell({ view, onNavigate, onLoginClick, children }: AppShellProps) {
  const { session } = useAuth()
  const [menuOpen, setMenuOpen] = useState(false)
  const roles = session?.roles ?? []
  const items = NAV_ITEMS.filter((item) => canOpen(item, roles))
  const groups = [...new Set(items.map((item) => item.group))]

  const navigation = (
    <nav aria-label="Hauptnavigation" className="flex-1 space-y-6 overflow-y-auto px-3 py-4">
      {groups.map((group) => (
        <div key={group}>
          <p className="px-3 text-xs font-semibold uppercase tracking-wider text-slate-500">
            {group}
          </p>
          <ul className="mt-2 space-y-1">
            {items
              .filter((item) => item.group === group)
              .map((item) => {
                const active = item.id === view
                return (
                  <li key={item.id}>
                    <button
                      type="button"
                      aria-current={active ? 'page' : undefined}
                      onClick={() => {
                        onNavigate(item.id)
                        setMenuOpen(false)
                      }}
                      className={`flex w-full items-center gap-3 rounded-lg px-3 py-2 text-sm font-medium transition ${
                        active
                          ? 'bg-indigo-600 text-white shadow-sm'
                          : 'text-slate-300 hover:bg-slate-800 hover:text-white'
                      }`}
                    >
                      <item.icon aria-hidden="true" className="h-4 w-4 shrink-0" />
                      {item.label}
                    </button>
                  </li>
                )
              })}
          </ul>
        </div>
      ))}
    </nav>
  )

  const brand = (
    <div className="flex items-center gap-3 px-6 py-5">
      <span className="flex h-9 w-9 items-center justify-center rounded-xl bg-indigo-500 text-white">
        <ShieldCheck aria-hidden="true" className="h-5 w-5" />
      </span>
      <div className="text-left">
        <p className="text-sm font-semibold leading-tight text-white">Versicherungsplattform</p>
        <p className="text-xs text-slate-400">Portfolio-Demo</p>
      </div>
    </div>
  )

  return (
    <div className="min-h-screen bg-gray-50 text-left">
      <aside className="fixed inset-y-0 left-0 z-30 hidden w-64 flex-col bg-slate-900 lg:flex">
        {brand}
        {navigation}
        <p className="border-t border-slate-800 px-6 py-4 text-xs text-slate-500">
          Demo-Umgebung · Lesen ohne Anmeldung
        </p>
      </aside>

      {menuOpen && (
        <div className="fixed inset-0 z-40 lg:hidden">
          <div
            className="absolute inset-0 bg-gray-900/50"
            aria-hidden="true"
            onClick={() => setMenuOpen(false)}
          />
          <aside className="absolute inset-y-0 left-0 flex w-64 flex-col bg-slate-900 shadow-xl">
            {brand}
            {navigation}
          </aside>
        </div>
      )}

      <div className="lg:pl-64">
        <header className="sticky top-0 z-20 flex items-center justify-between gap-3 border-b border-gray-200 bg-white/90 px-4 py-3 backdrop-blur sm:px-6">
          <button
            type="button"
            onClick={() => setMenuOpen((open) => !open)}
            aria-label={menuOpen ? 'Menü schließen' : 'Menü öffnen'}
            className="rounded-lg p-2 text-gray-600 hover:bg-gray-100 lg:hidden"
          >
            {menuOpen ? (
              <X aria-hidden="true" className="h-5 w-5" />
            ) : (
              <Menu aria-hidden="true" className="h-5 w-5" />
            )}
          </button>
          <span className="hidden text-sm text-gray-500 lg:block">
            {items.find((item) => item.id === view)?.label}
          </span>
          <UserMenu onLoginClick={onLoginClick} />
        </header>
        <main className="mx-auto max-w-7xl p-4 sm:p-6">{children}</main>
      </div>
    </div>
  )
}
