<script setup lang="ts">
import { ref, watch } from 'vue'
import Icon from './Icon.vue'

const props = defineProps<{
  src: string | null
  alt: string
}>()

const failed = ref(false)

watch(() => props.src, () => {
  failed.value = false
})
</script>

<template>
  <div class="product-image">
    <img v-if="src && !failed" :src="src" :alt="alt" loading="lazy" @error="failed = true" />
    <Icon v-else name="image" :size="28" />
  </div>
</template>

<style scoped>
.product-image {
  display: grid;
  place-items: center;
  overflow: hidden;
  background: var(--surface-muted);
  color: #6f6058;
}

.product-image img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}
</style>
