import apiClient from './apiClient'
import type { UnderwritingResult } from '../types/underwriting'

export async function checkUnderwriting(
  customerId: string,
  productId: string,
): Promise<UnderwritingResult> {
  const response = await apiClient.post<UnderwritingResult>('/api/underwriting/check', {
    customerId,
    productId,
  })
  return response.data
}
