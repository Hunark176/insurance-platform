import { FileText, ListFilter, Wallet } from 'lucide-react'
import { StatCard } from '@/components/ui/StatCard'
import { formatCurrency } from '@/utils/formatters'

interface ClaimStatsProps {
  totalClaims: number
  filteredCount: number
  totalAmount: number
}

export function ClaimStats({ totalClaims, filteredCount, totalAmount }: ClaimStatsProps) {
  return (
    <div className="mb-6 grid grid-cols-1 gap-4 md:grid-cols-3">
      <StatCard label="Anzahl Claims" value={totalClaims} icon={FileText} tone="indigo" />
      <StatCard label="Angezeigt" value={filteredCount} icon={ListFilter} tone="blue" />
      <StatCard
        label="Summe der Treffer auf dieser Seite"
        value={formatCurrency(totalAmount)}
        icon={Wallet}
        tone="green"
      />
    </div>
  )
}
