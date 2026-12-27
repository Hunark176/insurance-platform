import { useState } from 'react'
import { Package, Plus } from 'lucide-react'
import { fetchProducts } from '@/api/productService'
import { Badge } from '@/components/ui/Badge'
import { EmptyState } from '@/components/ui/EmptyState'
import { Notice } from '@/components/ui/Notice'
import { PageHeader } from '@/components/ui/PageHeader'
import { Spinner } from '@/components/ui/Spinner'
import { primaryButtonClass } from '@/components/ui/forms'
import { useAuth } from '@/features/auth/useAuth'
import { claimTypeLabel } from '@/features/claims/claimTypes'
import { useRemoteData } from '@/hooks/useRemoteData'
import { formatCurrency } from '@/utils/formatters'
import { CreateProductDialog } from './CreateProductDialog'

interface ProductsViewProps {
  onLoginRequired: () => void
}

export function ProductsView({ onLoginRequired }: ProductsViewProps) {
  const { session, hasAnyRole } = useAuth()
  const { data: products, loading, error, reload } = useRemoteData(fetchProducts)
  const [createOpen, setCreateOpen] = useState(false)
  const [created, setCreated] = useState('')

  return (
    <div>
      <PageHeader
        title="Produkte"
        description="Versicherungsprodukte mit Deckungssumme, Prämie und gedeckten Schadenarten"
        actions={
          <button
            type="button"
            className={primaryButtonClass}
            onClick={() => (session === null ? onLoginRequired() : setCreateOpen(true))}
            disabled={session !== null && !hasAnyRole('ADMIN')}
            title={
              session !== null && !hasAnyRole('ADMIN')
                ? 'Produkte dürfen nur Administratoren anlegen.'
                : undefined
            }
          >
            <Plus aria-hidden="true" className="h-4 w-4" />
            Produkt anlegen
          </button>
        }
      />
      {error && <Notice tone="error">{error}</Notice>}
      {created && <Notice tone="success">{created}</Notice>}
      {loading && !products && <Spinner />}
      {products && products.length === 0 && (
        <EmptyState icon={Package} title="Noch keine Produkte" />
      )}
      {products && products.length > 0 && (
        <div className="grid grid-cols-1 gap-4 md:grid-cols-2 xl:grid-cols-3">
          {products.map((product) => (
            <article
              key={product.id}
              className="flex flex-col rounded-2xl border border-gray-200 bg-white p-5 shadow-sm"
            >
              <div className="flex items-start justify-between gap-3">
                <div>
                  <h2 className="text-base font-semibold text-gray-900">{product.name}</h2>
                  <p className="mt-0.5 font-mono text-xs text-gray-500">{product.code}</p>
                </div>
                <Badge tone={product.active ? 'green' : 'gray'}>
                  {product.active ? 'Aktiv' : 'Inaktiv'}
                </Badge>
              </div>
              <dl className="mt-4 grid grid-cols-2 gap-3 text-sm">
                <div>
                  <dt className="text-xs text-gray-500">Deckungssumme</dt>
                  <dd className="font-semibold text-gray-900">
                    {formatCurrency(product.coverageLimit)}
                  </dd>
                </div>
                <div>
                  <dt className="text-xs text-gray-500">Prämie</dt>
                  <dd className="font-semibold text-gray-900">{formatCurrency(product.premium)}</dd>
                </div>
                <div className="col-span-2">
                  <dt className="text-xs text-gray-500">Jahreshöchstleistung</dt>
                  <dd className="font-semibold text-gray-900">
                    {product.annualAggregateFactor
                      ? `${product.annualAggregateFactor}-fache Deckungssumme (${formatCurrency(
                          product.coverageLimit * product.annualAggregateFactor,
                        )})`
                      : 'keine, nur Deckungssumme je Schaden'}
                  </dd>
                </div>
              </dl>
              <div className="mt-4 border-t border-gray-100 pt-4">
                <p className="mb-2 text-xs text-gray-500">Gedeckte Schadenarten</p>
                <div className="flex flex-wrap gap-2">
                  {product.claimTypes.map((type) => (
                    <Badge key={type} tone="indigo">
                      {claimTypeLabel(type)}
                    </Badge>
                  ))}
                </div>
              </div>
            </article>
          ))}
        </div>
      )}
      <CreateProductDialog
        open={createOpen}
        onClose={() => setCreateOpen(false)}
        onCreated={(product) => {
          setCreateOpen(false)
          setCreated(`Produkt „${product.name}“ wurde angelegt.`)
          reload()
        }}
      />
    </div>
  )
}
