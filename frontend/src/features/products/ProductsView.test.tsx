import { render, screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { authStore, toBasicToken } from '@/features/auth/authStore'
import type { Product } from '@/types/product'
import { ProductsView } from './ProductsView'

const { fetchProducts, createProduct } = vi.hoisted(() => ({
  fetchProducts: vi.fn(),
  createProduct: vi.fn(),
}))
vi.mock('@/api/productService', () => ({ fetchProducts, createProduct }))

const products: Product[] = [
  {
    id: '00000000-0000-7000-8000-000000000001',
    code: 'DEMO-COMPREHENSIVE',
    name: 'Privat-Komfortschutz',
    coverageLimit: 100000,
    premium: 49.9,
    active: true,
    annualAggregateFactor: null as unknown as number,
    claimTypes: ['AUTO', 'HOME', 'LIABILITY'],
  },
  {
    id: '00000000-0000-7000-8000-000000000002',
    code: 'PRIVAT-HAFTPFLICHT',
    name: 'Private Haftpflichtversicherung',
    coverageLimit: 10000000,
    premium: 68,
    active: true,
    annualAggregateFactor: 2,
    claimTypes: ['LIABILITY'],
  },
]

function login(role: 'ADMIN' | 'CLERK') {
  authStore.setSession({
    username: role.toLowerCase(),
    roles: [role],
    token: toBasicToken('u', 'p'),
    customerNumber: null,
  })
}

describe('ProductsView', () => {
  beforeEach(() => {
    fetchProducts.mockReset().mockResolvedValue(products)
    createProduct.mockReset()
  })
  afterEach(() => authStore.setSession(null))

  it('shows every product with the claim types it covers', async () => {
    render(<ProductsView onLoginRequired={vi.fn()} />)

    const comprehensive = (await screen.findByText('Privat-Komfortschutz')).closest('article')!
    expect(within(comprehensive).getByText('Kfz')).toBeInTheDocument()
    expect(within(comprehensive).getByText('Hausrat / Wohngebäude')).toBeInTheDocument()
    expect(within(comprehensive).getByText('Haftpflicht')).toBeInTheDocument()
    expect(within(comprehensive).queryByText('Leben')).not.toBeInTheDocument()
    expect(within(comprehensive).getByText(/keine, nur Deckungssumme/)).toBeInTheDocument()

    const liability = screen.getByText('Private Haftpflichtversicherung').closest('article')!
    expect(within(liability).getByText(/2-fache Deckungssumme/)).toBeInTheDocument()
  })

  it('asks anonymous visitors to log in before creating a product', async () => {
    const onLoginRequired = vi.fn()
    render(<ProductsView onLoginRequired={onLoginRequired} />)
    await screen.findByText('Privat-Komfortschutz')

    await userEvent.click(screen.getByRole('button', { name: /Produkt anlegen/ }))

    expect(onLoginRequired).toHaveBeenCalled()
  })

  it('only lets the administrator create products', async () => {
    login('CLERK')
    render(<ProductsView onLoginRequired={vi.fn()} />)
    await screen.findByText('Privat-Komfortschutz')

    expect(screen.getByRole('button', { name: /Produkt anlegen/ })).toBeDisabled()
  })

  it('requires at least one claim type and sends them in enum order', async () => {
    login('ADMIN')
    createProduct.mockResolvedValue({ ...products[0], name: 'Reise' })
    render(<ProductsView onLoginRequired={vi.fn()} />)
    await screen.findByText('Privat-Komfortschutz')

    await userEvent.click(screen.getByRole('button', { name: /Produkt anlegen/ }))
    const dialog = screen.getByRole('dialog')
    await userEvent.type(within(dialog).getByLabelText('Code'), 'REISE')
    await userEvent.type(within(dialog).getByLabelText('Name'), 'Reise')
    await userEvent.type(within(dialog).getByLabelText('Deckungssumme in Euro'), '5000')
    await userEvent.type(within(dialog).getByLabelText('Prämie in Euro'), '19.90')
    await userEvent.click(within(dialog).getByRole('button', { name: 'Produkt anlegen' }))

    expect(await within(dialog).findByRole('alert')).toHaveTextContent('Mindestens eine Schadenart')
    expect(createProduct).not.toHaveBeenCalled()

    await userEvent.click(within(dialog).getByLabelText('Haftpflicht'))
    await userEvent.click(within(dialog).getByLabelText('Kfz'))
    await userEvent.click(within(dialog).getByRole('button', { name: 'Produkt anlegen' }))

    await waitFor(() => expect(createProduct).toHaveBeenCalledTimes(1))
    expect(createProduct.mock.calls[0][0]).toMatchObject({
      code: 'REISE',
      coverageLimit: 5000,
      premium: 19.9,
      annualAggregateFactor: null,
      claimTypes: ['AUTO', 'LIABILITY'],
    })
    expect(await screen.findByText(/Produkt „Reise“ wurde angelegt/)).toBeInTheDocument()
  })
})
