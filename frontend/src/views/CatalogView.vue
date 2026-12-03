<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { api } from '../api'
import { ApiError } from '../api/http'
import type { Product } from '../api/types'
import ProductCard from '../components/ProductCard.vue'
import Skeleton from '../components/Skeleton.vue'
import StatusView from '../components/StatusView.vue'
import { useAuth } from '../stores/auth'
import { useCart } from '../stores/cart'

const auth = useAuth()
const cart = useCart()

const products = ref<Product[]>([])
const loading = ref(true)
const error = ref('')
const search = ref('')

const filtered = computed(() => {
  const term = search.value.trim().toLowerCase()
  if (!term) return products.value
  return products.value.filter((product) =>
    product.name.toLowerCase().includes(term) || product.description?.toLowerCase().includes(term))
})

const canBuy = computed(() => !auth.isAdmin.value)

async function load() {
  loading.value = true
  error.value = ''
  try {
    products.value = await api.products()
    cart.syncProducts(products.value)
  } catch (err) {
    error.value = err instanceof ApiError ? err.message : 'Não foi possível carregar o catálogo.'
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>

<template>
  <main class="page">
    <div class="page-header">
      <h1 class="title">Produtos</h1>
      <input v-model="search" class="input search" placeholder="Buscar produto" />
    </div>

    <div v-if="loading" class="grid">
      <div v-for="index in 6" :key="index" class="card skeleton-card">
        <Skeleton height="auto" radius="0" class="skeleton-cover" />
        <div class="skeleton-content">
          <Skeleton width="60%" height="20px" />
          <Skeleton height="12px" />
          <Skeleton width="75%" height="12px" />
          <div class="skeleton-bottom">
            <div class="skeleton-price">
              <Skeleton width="110px" height="26px" />
              <Skeleton width="80px" height="12px" />
            </div>
            <Skeleton width="96px" height="34px" radius="9999px" />
          </div>
        </div>
      </div>
    </div>
    <StatusView v-else-if="error" state="error" title="Ops" :message="error" @retry="load" />
    <StatusView
      v-else-if="filtered.length === 0"
      state="empty"
      title="Nada por aqui"
      :message="search ? 'Nenhum produto encontrado para essa busca.' : 'Nenhum produto disponível no momento.'"
    />

    <div v-else class="grid">
      <ProductCard
        v-for="product in filtered"
        :key="product.id"
        :product="product"
        :in-cart="cart.quantityOf(product.id)"
        :can-buy="canBuy"
        @add="cart.add"
      />
    </div>

    <RouterLink v-if="cart.count.value > 0 && canBuy" to="/checkout" class="floating button">
      Ver carrinho ({{ cart.count.value }})
    </RouterLink>
  </main>
</template>

<style scoped>
.search {
  width: min(280px, 100%);
}

.grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(260px, 1fr));
  gap: 16px;
}

.skeleton-card {
  display: flex;
  flex-direction: column;
  padding: 0;
  overflow: hidden;
}

.skeleton-cover {
  aspect-ratio: 4 / 3;
}

.skeleton-content {
  display: flex;
  flex-direction: column;
  gap: 12px;
  padding: 18px 20px 20px;
}

.skeleton-bottom {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  margin-top: 8px;
}

.skeleton-price {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.floating {
  position: fixed;
  right: 24px;
  bottom: 24px;
  height: 52px;
  box-shadow: 0 12px 30px rgba(213, 138, 69, 0.25);
}
</style>
