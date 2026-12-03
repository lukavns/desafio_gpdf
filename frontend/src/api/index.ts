import { request } from './http'
import type { Address, CepResult, Order, PaymentMethod, Product, ProductInput, User } from './types'

export const api = {
  me: () => request<User>('/api/auth/me'),

  products: (includeInactive = false) =>
    request<Product[]>(`/api/products${includeInactive ? '?includeInactive=true' : ''}`),
  createProduct: (input: ProductInput) =>
    request<Product>('/api/products', { method: 'POST', body: JSON.stringify(input) }),
  updateProduct: (id: number, input: ProductInput) =>
    request<Product>(`/api/products/${id}`, { method: 'PUT', body: JSON.stringify(input) }),
  deactivateProduct: (id: number) =>
    request<void>(`/api/products/${id}`, { method: 'DELETE' }),

  orders: () => request<Order[]>('/api/orders'),
  createOrder: (items: { productId: number, quantity: number }[], address: Address, paymentMethod: PaymentMethod) =>
    request<Order>('/api/orders', { method: 'POST', body: JSON.stringify({ items, address, paymentMethod }) }),

  cep: (cep: string) => request<CepResult>(`/api/addresses/cep/${cep}`),
}
