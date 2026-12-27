import apiClient from './apiClient'
import type { CreateCustomerRequest, Customer, CustomerPage } from '../types/customer'

const API_BASE_URL = '/api/customers'

export async function fetchCustomers(page = 0, size = 100): Promise<CustomerPage> {
  const response = await apiClient.get<CustomerPage>(API_BASE_URL, { params: { page, size } })
  return response.data
}

export async function createCustomer(request: CreateCustomerRequest): Promise<Customer> {
  const response = await apiClient.post<Customer>(API_BASE_URL, request)
  return response.data
}
