import { render, screen } from '@testing-library/react'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { authStore, toBasicToken } from '@/features/auth/authStore'
import App from './App'

vi.mock('@/features/dashboard/Dashboard', () => ({ Dashboard: () => <p>Dashboard-Inhalt</p> }))
vi.mock('@/features/claims/components/ClaimForm', () => ({ default: () => <p>Claims-Inhalt</p> }))
vi.mock('@/features/audit/AuditTrailView', () => ({ AuditTrailView: () => <p>Audit-Inhalt</p> }))
vi.mock('@/features/customers/CustomersView', () => ({ CustomersView: () => <p>Kunden-Inhalt</p> }))

function login(role: 'ADMIN' | 'CLERK' | 'CUSTOMER') {
  authStore.setSession({
    username: role.toLowerCase(),
    roles: [role],
    token: toBasicToken('u', 'p'),
    customerNumber: null,
  })
}

describe('App navigation', () => {
  beforeEach(() => {
    window.location.hash = ''
  })
  afterEach(() => authStore.setSession(null))

  it('opens the overview and offers only the public views to visitors', () => {
    render(<App />)

    expect(screen.getByText('Dashboard-Inhalt')).toBeInTheDocument()
    const nav = screen.getByRole('navigation', { name: 'Hauptnavigation' })
    expect(nav).toHaveTextContent('Schadenfälle')
    expect(nav).toHaveTextContent('Produkte')
    expect(nav).not.toHaveTextContent('Kunden')
    expect(nav).not.toHaveTextContent('Audit-Trail')
  })

  it('adds the customers for a clerk, the audit trail only for the administrator', () => {
    login('CLERK')
    const { unmount } = render(<App />)
    expect(screen.getByRole('navigation')).toHaveTextContent('Kunden')
    expect(screen.getByRole('navigation')).not.toHaveTextContent('Audit-Trail')
    unmount()

    authStore.setSession(null)
    login('ADMIN')
    render(<App />)
    expect(screen.getByRole('navigation')).toHaveTextContent('Audit-Trail')
  })

  it('opens the view named in the url hash', () => {
    window.location.hash = '#/claims'

    render(<App />)

    expect(screen.getByText('Claims-Inhalt')).toBeInTheDocument()
  })

  it('falls back to the overview for a view the user may not open', () => {
    window.location.hash = '#/audit'

    render(<App />)

    expect(screen.getByText('Dashboard-Inhalt')).toBeInTheDocument()
    expect(screen.queryByText('Audit-Inhalt')).not.toBeInTheDocument()
  })

  it('shows the audit trail to the administrator', () => {
    login('ADMIN')
    window.location.hash = '#/audit'

    render(<App />)

    expect(screen.getByText('Audit-Inhalt')).toBeInTheDocument()
  })
})
