import { useCallback, useEffect, useState } from 'react'
import { AppShell } from '@/app/AppShell'
import { NAV_ITEMS, canOpen } from '@/app/navigation'
import { useHashView } from '@/app/useHashView'
import { AuditTrailView } from '@/features/audit/AuditTrailView'
import { LoginDialog } from '@/features/auth/LoginDialog'
import { useAuth } from '@/features/auth/useAuth'
import ClaimForm from '@/features/claims/components/ClaimForm'
import { CreditNotesView } from '@/features/billing/CreditNotesView'
import { CustomersView } from '@/features/customers/CustomersView'
import { Dashboard } from '@/features/dashboard/Dashboard'
import { PayoutsView } from '@/features/billing/PayoutsView'
import { PolicyManagement } from '@/features/policies/components/PolicyManagement'
import { ProductsView } from '@/features/products/ProductsView'

function App() {
  const { session } = useAuth()
  const [view, setView] = useHashView()
  const [loginOpen, setLoginOpen] = useState(false)
  const openLogin = useCallback(() => setLoginOpen(true), [])
  const closeLogin = useCallback(() => setLoginOpen(false), [])

  // A view that needs a role is not shown after logging out; fall back to the overview.
  const roles = session?.roles ?? []
  const item = NAV_ITEMS.find((candidate) => candidate.id === view)
  const allowed = item !== undefined && canOpen(item, roles)
  useEffect(() => {
    if (!allowed && view !== 'dashboard') {
      setView('dashboard')
    }
  }, [allowed, view, setView])

  return (
    <>
      <AppShell view={allowed ? view : 'dashboard'} onNavigate={setView} onLoginClick={openLogin}>
        {(!allowed || view === 'dashboard') && <Dashboard onNavigate={setView} />}
        {allowed && view === 'claims' && <ClaimForm onLoginRequired={openLogin} />}
        {allowed && view === 'policies' && <PolicyManagement onLoginRequired={openLogin} />}
        {allowed && view === 'products' && <ProductsView onLoginRequired={openLogin} />}
        {allowed && view === 'customers' && <CustomersView />}
        {allowed && view === 'payouts' && <PayoutsView onLoginRequired={openLogin} />}
        {allowed && view === 'creditNotes' && <CreditNotesView />}
        {allowed && view === 'audit' && <AuditTrailView />}
      </AppShell>
      <LoginDialog open={loginOpen} onClose={closeLogin} />
    </>
  )
}

export default App
