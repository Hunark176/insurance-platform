import { CheckCircle2, Search, ShieldCheck } from 'lucide-react'
import { StatCard } from '@/components/ui/StatCard'

interface PolicyStatsProps {
  totalPolicies: number
  activePolicies: number
  filteredCount: number
}

export function PolicyStats({ totalPolicies, activePolicies, filteredCount }: PolicyStatsProps) {
  return (
    <div className="mb-6 grid grid-cols-1 gap-4 md:grid-cols-3">
      <StatCard label="Anzahl Policen" value={totalPolicies} icon={ShieldCheck} tone="indigo" />
      <StatCard label="Aktive Policen" value={activePolicies} icon={CheckCircle2} tone="green" />
      <StatCard label="Suchergebnisse" value={filteredCount} icon={Search} tone="blue" />
    </div>
  )
}
