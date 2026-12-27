import apiClient from './apiClient'
import type { CreateProductRequest, Product } from '../types/product'

const API_BASE_URL = '/api/products'

export async function fetchProducts(): Promise<Product[]> {
  const response = await apiClient.get<Product[]>(API_BASE_URL)
  return response.data
}

export async function createProduct(request: CreateProductRequest): Promise<Product> {
  const response = await apiClient.post<Product>(API_BASE_URL, request)
  return response.data
}
