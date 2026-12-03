<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { api } from '../api'
import { ApiError } from '../api/http'
import type { Order } from '../api/types'
import Icon from '../components/Icon.vue'
import ProductImage from '../components/ProductImage.vue'
import Skeleton from '../components/Skeleton.vue'
import StatusView from '../components/StatusView.vue'
import { useAuth } from '../stores/auth'
import { formatDate, formatPrice } from '../utils/format'
import { paymentLabel } from '../utils/payment'

const auth = useAuth()

const orders = ref<Order[]>([])
const loading = ref(true)
const error = ref('')
const expanded = ref<number | null>(null)

const total = computed(() => orders.value.reduce((sum, order) => sum + order.total, 0))

function toggle(orderId: number) {
  expanded.value = expanded.value === orderId ? null : orderId
}

function itemCount(order: Order) {
  return order.items.reduce((sum, item) => sum + item.quantity, 0)
}

function formatCepValue(cep: string) {
  return `${cep.slice(0, 5)}-${cep.slice(5)}`
}

async function load() {
  loading.value = true
  error.value = ''
  try {
    orders.value = await api.orders()
    expanded.value = orders.value[0]?.id ?? null
  } catch (err) {
    error.value = err instanceof ApiError ? err.message : 'Não foi possível carregar os pedidos.'
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>

<template>
  <main class="page">
    <div class="page-header">
      <div>
        <h1 class="title">{{ auth.isAdmin.value ? 'Pedidos' : 'Meus pedidos' }}</h1>
        <p v-if="orders.length" class="subtitle">
          {{ orders.length }} {{ orders.length === 1 ? 'pedido' : 'pedidos' }}, somando {{ formatPrice(total) }}
        </p>
      </div>
    </div>

    <div v-if="loading" class="list">
      <div v-for="index in 3" :key="index" class="card order">
        <div class="order-summary">
          <Skeleton width="48px" height="48px" radius="12px" />
          <div class="skeleton-stack">
            <Skeleton width="120px" height="18px" />
            <Skeleton width="180px" height="12px" />
          </div>
          <Skeleton width="90px" height="24px" class="skeleton-total" />
        </div>
      </div>
    </div>
    <StatusView v-else-if="error" state="error" title="Ops" :message="error" @retry="load" />
    <StatusView
      v-else-if="orders.length === 0"
      state="empty"
      title="Nenhum pedido ainda"
      :message="auth.isAdmin.value ? 'Os pedidos dos clientes aparecem aqui.' : 'Seus pedidos confirmados aparecem aqui.'"
    >
      <RouterLink v-if="!auth.isAdmin.value" to="/" class="button small">Ver produtos</RouterLink>
    </StatusView>

    <div v-else class="list">
      <article v-for="order in orders" :key="order.id" class="card order" :class="{ open: expanded === order.id }">
        <button class="order-summary" :aria-expanded="expanded === order.id" @click="toggle(order.id)">
          <div class="thumbs">
            <ProductImage
              v-for="item in order.items.slice(0, 3)"
              :key="item.productId"
              :src="item.productImageUrl"
              :alt="item.productName"
              class="thumb"
            />
          </div>

          <div class="order-info">
            <strong>Pedido #{{ order.id }}</strong>
            <span>{{ formatDate(order.createdAt) }}</span>
            <span v-if="auth.isAdmin.value">{{ order.customer }}</span>
          </div>

          <div class="order-meta">
            <span class="pill success">Confirmado</span>
            <span class="count">{{ itemCount(order) }} {{ itemCount(order) === 1 ? 'item' : 'itens' }}</span>
          </div>

          <strong class="total">{{ formatPrice(order.total) }}</strong>
          <Icon name="chevron" class="chevron" />
        </button>

        <div v-if="expanded === order.id" class="details">
          <table class="items">
            <thead>
              <tr>
                <th>Produto</th>
                <th>Qtd.</th>
                <th>Preço unitário</th>
                <th>Subtotal</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="item in order.items" :key="item.productId">
                <td>
                  <div class="product-cell">
                    <ProductImage :src="item.productImageUrl" :alt="item.productName" class="item-thumb" />
                    {{ item.productName }}
                  </div>
                </td>
                <td>{{ item.quantity }}</td>
                <td>{{ formatPrice(item.unitPrice) }}</td>
                <td>{{ formatPrice(item.subtotal) }}</td>
              </tr>
            </tbody>
          </table>

          <div class="info-grid">
            <section class="info">
              <h4><Icon name="pin" :size="18" /> Entrega</h4>
              <p>{{ order.address.street }}, {{ order.address.number }}</p>
              <p v-if="order.address.complement">{{ order.address.complement }}</p>
              <p>{{ order.address.neighborhood }}</p>
              <p>{{ order.address.city }}/{{ order.address.state }}</p>
              <p>CEP {{ formatCepValue(order.address.cep) }}</p>
            </section>

            <section class="info">
              <h4><Icon name="card" :size="18" /> Pagamento</h4>
              <p>{{ paymentLabel(order.paymentMethod) }}</p>
              <p class="muted">{{ order.paymentMethod === 'PIX' ? 'Pago na confirmação' : 'Pagamento na entrega' }}</p>
            </section>

            <section class="info">
              <h4><Icon name="receipt" :size="18" /> Resumo</h4>
              <div class="info-line">
                <span>Itens</span>
                <span>{{ itemCount(order) }}</span>
              </div>
              <div class="info-line">
                <span>Data</span>
                <span>{{ formatDate(order.createdAt) }}</span>
              </div>
              <div v-if="auth.isAdmin.value" class="info-line">
                <span>Cliente</span>
                <span>{{ order.customer }}</span>
              </div>
              <div class="info-line strong">
                <span>Total</span>
                <span>{{ formatPrice(order.total) }}</span>
              </div>
            </section>
          </div>
        </div>
      </article>
    </div>
  </main>
</template>

<style scoped>
.list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.order {
  padding: 0;
  overflow: hidden;
  transition: border-color 0.2s;
}

.order.open {
  border-color: #4a372e;
}

.order-summary {
  display: flex;
  align-items: center;
  gap: 18px;
  width: 100%;
  padding: 18px 20px;
  border: 0;
  background: transparent;
  text-align: left;
  cursor: pointer;
}

.order-summary:hover {
  background: rgba(255, 248, 240, 0.02);
}

.thumbs {
  display: flex;
  flex-shrink: 0;
  width: 96px;
}

.thumb {
  width: 48px;
  height: 48px;
  border: 2px solid var(--card);
  border-radius: 12px;
}

.thumb + .thumb {
  margin-left: -20px;
}

.order-info {
  display: flex;
  flex: 1;
  flex-direction: column;
  min-width: 0;
}

.order-info strong {
  font-size: 17px;
}

.order-info span,
.count {
  font-size: 13px;
  color: var(--secondary);
}

.order-meta {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 4px;
}

.total {
  min-width: 110px;
  text-align: right;
  font-size: 20px;
  color: var(--brand-soft);
}

.chevron {
  flex-shrink: 0;
  color: var(--secondary);
  transition: transform 0.2s;
}

.order.open .chevron {
  transform: rotate(180deg);
}

.details {
  display: flex;
  flex-direction: column;
  gap: 20px;
  padding: 4px 20px 20px;
  border-top: 1px solid var(--border);
  animation: reveal 0.2s ease-out;
}

@keyframes reveal {
  from {
    opacity: 0;
    transform: translateY(-4px);
  }
}

.items {
  width: 100%;
  border-collapse: collapse;
}

.items th {
  padding: 14px 0 10px;
  text-align: left;
  font-size: 13px;
  font-weight: 500;
  color: var(--secondary);
  border-bottom: 1px solid var(--border);
}

.items td {
  padding: 10px 0;
  border-bottom: 1px solid var(--border);
}

.items th:not(:first-child),
.items td:not(:first-child) {
  text-align: right;
}

.product-cell {
  display: flex;
  align-items: center;
  gap: 12px;
}

.item-thumb {
  width: 40px;
  height: 40px;
  border-radius: 10px;
}

.info-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 12px;
}

.info {
  display: flex;
  flex-direction: column;
  gap: 4px;
  padding: 16px;
  background: var(--card-elevated);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  font-size: 14px;
}

.info h4 {
  display: flex;
  align-items: center;
  gap: 8px;
  margin: 0 0 6px;
  font-size: 15px;
  font-weight: 600;
  color: var(--brand-soft);
}

.info p {
  color: var(--secondary);
}

.info .muted {
  font-size: 13px;
}

.info-line {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  color: var(--secondary);
}

.info-line.strong {
  margin-top: 6px;
  padding-top: 8px;
  border-top: 1px solid var(--border);
  color: var(--primary);
  font-weight: 600;
}

.skeleton-stack {
  display: flex;
  flex: 1;
  flex-direction: column;
  gap: 8px;
}

@media (max-width: 760px) {
  .info-grid {
    grid-template-columns: 1fr;
  }

  .order-meta,
  .thumbs {
    display: none;
  }
}
</style>
