import apiClient from './apiClient'
import type { CreditNotePage, Payout, PayoutPage } from '../types/billing'

export async function fetchPayouts(page = 0, size = 100): Promise<PayoutPage> {
  const response = await apiClient.get<PayoutPage>('/api/payouts', { params: { page, size } })
  return response.data
}

export async function executePayout(id: string): Promise<Payout> {
  const response = await apiClient.post<Payout>(`/api/payouts/${id}/pay`)
  return response.data
}

export async function fetchCreditNotes(page = 0, size = 100): Promise<CreditNotePage> {
  const response = await apiClient.get<CreditNotePage>('/api/credit-notes', {
    params: { page, size },
  })
  return response.data
}
