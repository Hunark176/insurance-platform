import { useState } from 'react'
import { Plus, RefreshCw } from 'lucide-react'
import { Notice } from '@/components/ui/Notice'
import { PageHeader } from '@/components/ui/PageHeader'
import { primaryButtonClass, secondaryButtonClass } from '@/components/ui/forms'
import { useAuth } from '@/features/auth/useAuth'
import { usePolicies } from '@/features/policies/hooks/usePolicies'
import { IssuePolicyDialog } from './IssuePolicyDialog'
import { PolicyStats } from './PolicyStats'
import { PolicyTable } from './PolicyTable'

interface PolicyManagementProps {
  onLoginRequired: () => void
}

export function PolicyManagement({ onLoginRequired }: PolicyManagementProps) {
  const {
    policies,
    filteredPolicies,
    message,
    loading,
    search,
    setSearch,
    sortField,
    sortDirection,
    page,
    totalPages,
    totalPolicies,
    cancellingId,
    handleLoadPolicies,
    handleSort,
    handlePageChange,
    handleCancel,
  } = usePolicies()
  const { session, hasAnyRole } = useAuth()
  const [issueOpen, setIssueOpen] = useState(false)
  const [issued, setIssued] = useState('')

  return (
    <div>
      <PageHeader
        title="Policenverwaltung"
        description="Übersicht und Verwaltung der Versicherungspolicen"
        actions={
          <>
            <button
              type="button"
              className={primaryButtonClass}
              onClick={() => (session === null ? onLoginRequired() : setIssueOpen(true))}
              disabled={session !== null && !hasAnyRole('CLERK', 'ADMIN')}
              title={
                session !== null && !hasAnyRole('CLERK', 'ADMIN')
                  ? 'Policen stellt nur die Sachbearbeitung aus.'
                  : undefined
              }
            >
              <Plus aria-hidden="true" className="h-4 w-4" />
              Police ausstellen
            </button>
            <button
              type="button"
              className={secondaryButtonClass}
              onClick={handleLoadPolicies}
              disabled={loading}
            >
              <RefreshCw
                aria-hidden="true"
                className={`h-4 w-4 ${loading ? 'animate-spin' : ''}`}
              />
              {loading ? 'Lade Daten…' : 'Aktualisieren'}
            </button>
          </>
        }
      />

      {issued && <Notice tone="success">{issued}</Notice>}
      {message && <Notice tone={message.tone}>{message.text}</Notice>}

      <PolicyStats
        totalPolicies={totalPolicies}
        activePolicies={policies.filter((policy) => policy.status === 'ACTIVE').length}
        filteredCount={filteredPolicies.length}
      />
      <PolicyTable
        policies={policies}
        filteredPolicies={filteredPolicies}
        loading={loading}
        search={search}
        setSearch={setSearch}
        sortField={sortField}
        sortDirection={sortDirection}
        onSort={handleSort}
        onLoadPolicies={handleLoadPolicies}
        page={page}
        totalPages={totalPages}
        totalPolicies={totalPolicies}
        onPageChange={handlePageChange}
        cancellingId={cancellingId}
        onCancel={handleCancel}
        onLoginRequired={onLoginRequired}
      />
      <IssuePolicyDialog
        open={issueOpen}
        onClose={() => setIssueOpen(false)}
        onIssued={(policy) => {
          setIssueOpen(false)
          setIssued(`Police #${policy.id.slice(-8)} für ${policy.customerName} wurde ausgestellt.`)
          void handleLoadPolicies()
        }}
      />
    </div>
  )
}
