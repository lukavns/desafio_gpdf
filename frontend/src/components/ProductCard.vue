<script setup lang="ts">
import { computed } from 'vue'
import type { Product } from '../api/types'
import { formatPrice } from '../utils/format'
import ProductImage from './ProductImage.vue'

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
    <div class="cover">
      <ProductImage :src="product.imageUrl" :alt="product.name" class="image" />
      <span v-if="product.stock === 0" class="pill danger tag">Esgotado</span>
      <span v-else-if="product.stock <= 5" class="pill tag">Últimas {{ product.stock }} unidades</span>
    </div>

    <div class="content">
      <h3>{{ product.name }}</h3>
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
    </div>
  </article>
</template>

<style scoped>
.product {
  display: flex;
  flex-direction: column;
  padding: 0;
  overflow: hidden;
  transition: border-color 0.2s, transform 0.2s;
}

.product:hover {
  border-color: #4a372e;
  transform: translateY(-2px);
}

.cover {
  position: relative;
}

.image {
  aspect-ratio: 4 / 3;
}

.tag {
  position: absolute;
  top: 12px;
  left: 12px;
  background: rgba(14, 10, 8, 0.82);
  backdrop-filter: blur(6px);
}

.content {
  display: flex;
  flex: 1;
  flex-direction: column;
  gap: 8px;
  padding: 18px 20px 20px;
}

.content h3 {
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
  margin-top: 8px;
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
