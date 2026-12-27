import { useState } from 'react'
import { Plus, RefreshCw } from 'lucide-react'
import { useClaims } from '@/features/claims/hooks/useClaims'
import { useAuth } from '@/features/auth/useAuth'
import { Notice } from '@/components/ui/Notice'
import { PageHeader } from '@/components/ui/PageHeader'
import { primaryButtonClass, secondaryButtonClass } from '@/components/ui/forms'
import { ReportClaimDialog } from './ReportClaimDialog'
import { ClaimStats } from './ClaimStats'
import { ClaimTable } from './ClaimTable'

interface ClaimFormProps {
  onLoginRequired: () => void
}

export function ClaimForm({ onLoginRequired }: ClaimFormProps) {
  const {
    claims,
    filteredClaims,
    message,
    loading,
    search,
    setSearch,
    sortField,
    sortDirection,
    totalAmount,
    page,
    totalClaims,
    totalPages,
    handleLoadClaims,
    handleSort,
    handlePageChange,
    handleStatusChange,
    updatingId,
  } = useClaims()
  const { session } = useAuth()
  const [reportOpen, setReportOpen] = useState(false)

  return (
    <div>
      <PageHeader
        title="Schadenfälle"
        description="Übersicht und Bearbeitung der gemeldeten Schäden"
        actions={
          <>
            <button
              type="button"
              onClick={() => (session === null ? onLoginRequired() : setReportOpen(true))}
              className={primaryButtonClass}
            >
              <Plus aria-hidden="true" className="h-4 w-4" />
              Schaden melden
            </button>
            <button
              type="button"
              onClick={handleLoadClaims}
              disabled={loading}
              className={secondaryButtonClass}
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

      {message && <Notice tone={message.tone}>{message.text}</Notice>}

      <ClaimStats
        totalClaims={totalClaims}
        filteredCount={filteredClaims.length}
        totalAmount={totalAmount}
      />

      <ClaimTable
        claims={claims}
        filteredClaims={filteredClaims}
        loading={loading}
        search={search}
        setSearch={setSearch}
        sortField={sortField}
        sortDirection={sortDirection}
        onSort={handleSort}
        onLoadClaims={handleLoadClaims}
        page={page}
        totalPages={totalPages}
        totalClaims={totalClaims}
        onPageChange={handlePageChange}
        updatingId={updatingId}
        onStatusChange={handleStatusChange}
        onLoginRequired={onLoginRequired}
      />
      <ReportClaimDialog
        open={reportOpen}
        onClose={() => setReportOpen(false)}
        onReported={() => {
          setReportOpen(false)
          void handleLoadClaims()
        }}
      />
    </div>
  )
}

export default ClaimForm
