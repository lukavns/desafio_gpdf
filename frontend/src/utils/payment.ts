import type { PaymentMethod } from '../api/types'

export const paymentMethods: { value: PaymentMethod, label: string, hint: string }[] = [
  { value: 'PIX', label: 'Pix', hint: 'Aprovação na hora' },
  { value: 'CREDIT_CARD', label: 'Cartão de crédito', hint: 'Na entrega' },
  { value: 'DEBIT_CARD', label: 'Cartão de débito', hint: 'Na entrega' },
  { value: 'CASH', label: 'Dinheiro', hint: 'Na entrega' },
]

export function paymentLabel(method: PaymentMethod) {
  return paymentMethods.find((item) => item.value === method)?.label ?? method
}
