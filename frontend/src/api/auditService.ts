import apiClient from './apiClient'
import type { AuditPage } from '../types/audit'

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
