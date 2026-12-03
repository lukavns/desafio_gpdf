<script setup lang="ts">
import { computed } from 'vue'
import type { Product } from '../api/types'
import { formatPrice } from '../utils/format'

const props = defineProps<{
  product: Product
  inCart: number
  canBuy: boolean
}>()

defineEmits<{ add: [product: Product] }>()

const available = computed(() => props.product.stock - props.inCart)
</script>

<template>
  <article class="product card">
    <div class="top">
      <h3>{{ product.name }}</h3>
      <span v-if="product.stock === 0" class="pill danger">Esgotado</span>
      <span v-else-if="product.stock <= 5" class="pill">Últimas {{ product.stock }}</span>
    </div>

    <p class="description">{{ product.description || 'Sem descrição.' }}</p>

    <div class="bottom">
      <div>
        <strong class="price">{{ formatPrice(product.price) }}</strong>
        <span class="stock">{{ product.stock }} em estoque</span>
      </div>
      <button
        v-if="canBuy"
        class="button small"
        :disabled="available <= 0"
        @click="$emit('add', product)"
      >
        {{ inCart > 0 ? `No carrinho (${inCart})` : 'Adicionar' }}
      </button>
    </div>
  </article>
</template>

<style scoped>
.product {
  display: flex;
  flex-direction: column;
  gap: 12px;
  transition: border-color 0.2s, transform 0.2s;
}

.product:hover {
  border-color: #4a372e;
  transform: translateY(-2px);
}

.top {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
}

.top h3 {
  font-size: 18px;
  font-weight: 600;
}

.description {
  flex: 1;
  color: var(--secondary);
  font-size: 14px;
}

.bottom {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 12px;
}

.price {
  display: block;
  font-size: 24px;
  font-weight: 700;
  color: var(--brand-soft);
}

.stock {
  font-size: 13px;
  color: var(--secondary);
}
</style>
