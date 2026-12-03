export type Role = 'ADMIN' | 'CLIENT'

export type PaymentMethod = 'PIX' | 'CREDIT_CARD' | 'DEBIT_CARD' | 'CASH'

export interface User {
  id: number
  name: string
  username: string
  role: Role
}

export interface Product {
  id: number
  name: string
  description: string | null
  price: number
  stock: number
  imageUrl: string | null
  active: boolean
}

export interface ProductInput {
  name: string
  description: string
  price: number | null
  stock: number | null
  imageUrl: string
  active?: boolean
}

export interface Address {
  cep: string
  street: string
  number: string
  complement: string
  neighborhood: string
  city: string
  state: string
}

export interface CepResult {
  cep: string
  street: string
  complement: string
  neighborhood: string
  city: string
  state: string
}

export interface OrderItem {
  productId: number
  productName: string
  productImageUrl: string | null
  quantity: number
  unitPrice: number
  subtotal: number
}

export interface Order {
  id: number
  customer: string
  items: OrderItem[]
  total: number
  paymentMethod: PaymentMethod
  address: Address
  createdAt: string
}

export interface ApiErrorBody {
  status: number
  message: string
  fieldErrors?: Record<string, string> | null
}
