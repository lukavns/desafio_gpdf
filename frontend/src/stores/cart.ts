import { computed, reactive, watch } from 'vue'
import type { Product } from '../api/types'

export interface CartLine {
  product: Product
  quantity: number
}

const storageKey = 'catalog.cart'
const lines = reactive<CartLine[]>(JSON.parse(localStorage.getItem(storageKey) ?? '[]'))

watch(lines, () => localStorage.setItem(storageKey, JSON.stringify(lines)), { deep: true })

export function useCart() {
  const count = computed(() => lines.reduce((sum, line) => sum + line.quantity, 0))
  const estimatedTotal = computed(() => lines.reduce((sum, line) => sum + line.product.price * line.quantity, 0))

  function quantityOf(productId: number) {
    return lines.find((line) => line.product.id === productId)?.quantity ?? 0
  }

  function add(product: Product) {
    const line = lines.find((item) => item.product.id === product.id)
    if (line) {
      line.quantity = Math.min(line.quantity + 1, product.stock)
      line.product = product
    } else if (product.stock > 0) {
      lines.push({ product, quantity: 1 })
    }
  }

  function setQuantity(productId: number, quantity: number) {
    const index = lines.findIndex((line) => line.product.id === productId)
    if (index === -1) return
    if (quantity <= 0) {
      lines.splice(index, 1)
    } else {
      lines[index].quantity = quantity
    }
  }

  function syncProducts(products: Product[]) {
    for (const line of lines) {
      const fresh = products.find((product) => product.id === line.product.id)
      if (fresh) line.product = fresh
    }
  }

  function clear() {
    lines.splice(0, lines.length)
  }

  return { lines, count, estimatedTotal, quantityOf, add, setQuantity, syncProducts, clear }
}
