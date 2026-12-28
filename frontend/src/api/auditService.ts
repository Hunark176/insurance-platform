import apiClient from './apiClient'
import type { AuditPage, CustomerHistoryPage } from '../types/audit'

export async function fetchAuditTrail(
  entityType: string,
  entityId: string,
  page = 0,
  size = 50,
): Promise<AuditPage> {
  const response = await apiClient.get<AuditPage>('/api/audit-trail', {
    params: { entityType, entityId, page, size },
  })
  return response.data
}

/** Everything logged for a customer and their policies, claims and billing documents. */
export async function fetchCustomerHistory(
  customerId: string,
  page = 0,
  size = 50,
): Promise<CustomerHistoryPage> {
  const response = await apiClient.get<CustomerHistoryPage>(
    `/api/audit-trail/customers/${customerId}`,
    { params: { page, size } },
  )
  return response.data
}
