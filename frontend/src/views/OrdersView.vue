<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { api } from '../api'
import { ApiError } from '../api/http'
import type { Order } from '../api/types'
import Skeleton from '../components/Skeleton.vue'
import StatusView from '../components/StatusView.vue'
import { useAuth } from '../stores/auth'
import { formatDate, formatPrice } from '../utils/format'

const auth = useAuth()

const orders = ref<Order[]>([])
const loading = ref(true)
const error = ref('')

const total = computed(() => orders.value.reduce((sum, order) => sum + order.total, 0))

async function load() {
  loading.value = true
  error.value = ''
  try {
    orders.value = await api.orders()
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
        <p class="eyebrow">{{ auth.isAdmin.value ? 'Todos os clientes' : 'Histórico' }}</p>
        <h1 class="title">{{ auth.isAdmin.value ? 'Pedidos' : 'Meus pedidos' }}</h1>
      </div>
      <span v-if="orders.length" class="pill">{{ orders.length }} pedidos · {{ formatPrice(total) }}</span>
    </div>

    <div v-if="loading" class="list">
      <div v-for="index in 3" :key="index" class="card order">
        <div class="order-header">
          <div class="skeleton-stack">
            <Skeleton width="120px" height="20px" />
            <Skeleton width="160px" height="12px" />
          </div>
          <Skeleton width="100px" height="26px" />
        </div>
        <div class="skeleton-stack items">
          <Skeleton width="55%" />
          <Skeleton width="40%" />
        </div>
        <Skeleton width="65%" height="12px" />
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
      <article v-for="order in orders" :key="order.id" class="card order">
        <header class="order-header">
          <div>
            <h3>Pedido #{{ order.id }}</h3>
            <p class="meta">
              {{ formatDate(order.createdAt) }}
              <template v-if="auth.isAdmin.value"> · {{ order.customer }}</template>
            </p>
          </div>
          <strong class="total">{{ formatPrice(order.total) }}</strong>
        </header>

        <ul class="items">
          <li v-for="item in order.items" :key="item.productId">
            <span>{{ item.quantity }}× {{ item.productName }}</span>
            <span class="muted">{{ formatPrice(item.unitPrice) }} un. · {{ formatPrice(item.subtotal) }}</span>
          </li>
        </ul>

        <p class="address">
          {{ order.address.street }}, {{ order.address.number }}
          <template v-if="order.address.complement"> - {{ order.address.complement }}</template>
          · {{ order.address.neighborhood }} · {{ order.address.city }}/{{ order.address.state }}
        </p>
      </article>
    </div>
  </main>
</template>

<style scoped>
.list {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.order {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.order-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 12px;
}

.order-header h3 {
  font-size: 18px;
  font-weight: 600;
}

.meta,
.address,
.muted {
  font-size: 13px;
  color: var(--secondary);
}

.total {
  font-size: 22px;
  color: var(--brand-soft);
}

.skeleton-stack {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.items {
  list-style: none;
  margin: 0;
  padding: 12px 0;
  border-top: 1px solid var(--border);
  border-bottom: 1px solid var(--border);
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.items li {
  display: flex;
  justify-content: space-between;
  gap: 12px;
}
</style>
