import {
  Banknote,
  FileText,
  History,
  LayoutDashboard,
  Package,
  ReceiptText,
  ShieldCheck,
  Users,
  type LucideIcon,
} from 'lucide-react'
import type { Role } from '@/types/auth'

export type ViewId =
  | 'dashboard'
  | 'claims'
  | 'policies'
  | 'products'
  | 'customers'
  | 'payouts'
  | 'creditNotes'
  | 'audit'

export interface NavItem {
  id: ViewId
  label: string
  icon: LucideIcon
  /** Roles that may open the view; without it everybody (also anonymous visitors) may. */
  roles?: Role[]
  group: 'Überblick' | 'Versicherung' | 'Abrechnung' | 'Verwaltung'
}

export const NAV_ITEMS: NavItem[] = [
  { id: 'dashboard', label: 'Übersicht', icon: LayoutDashboard, group: 'Überblick' },
  { id: 'claims', label: 'Schadenfälle', icon: FileText, group: 'Versicherung' },
  { id: 'policies', label: 'Policen', icon: ShieldCheck, group: 'Versicherung' },
  { id: 'products', label: 'Produkte', icon: Package, group: 'Versicherung' },
  {
    id: 'customers',
    label: 'Kunden',
    icon: Users,
    roles: ['CLERK', 'ADMIN'],
    group: 'Versicherung',
  },
  { id: 'payouts', label: 'Auszahlungen', icon: Banknote, group: 'Abrechnung' },
  { id: 'creditNotes', label: 'Gutschriften', icon: ReceiptText, group: 'Abrechnung' },
  { id: 'audit', label: 'Audit-Trail', icon: History, roles: ['ADMIN'], group: 'Verwaltung' },
]

export function isViewId(value: string): value is ViewId {
  return NAV_ITEMS.some((item) => item.id === value)
}

/** Whether a user with the given roles (empty = not logged in) may open the view. */
export function canOpen(item: NavItem, roles: readonly Role[]): boolean {
  return item.roles === undefined || item.roles.some((role) => roles.includes(role))
}
