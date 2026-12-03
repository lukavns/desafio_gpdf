<script setup lang="ts">
defineProps<{
  state: 'loading' | 'empty' | 'error'
  title?: string
  message?: string
}>()

defineEmits<{ retry: [] }>()
</script>

<template>
  <div class="status card" :class="state">
    <div v-if="state === 'loading'" class="spinner" />
    <h3 v-if="title">{{ title }}</h3>
    <p v-if="message">{{ message }}</p>
    <slot />
    <button v-if="state === 'error'" class="button ghost small" @click="$emit('retry')">Tentar novamente</button>
  </div>
</template>

<style scoped>
.status {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 10px;
  padding: 48px 24px;
  text-align: center;
}

.status p {
  color: var(--secondary);
  max-width: 420px;
}

.status.error h3 {
  color: var(--red);
}

.spinner {
  width: 32px;
  height: 32px;
  border: 3px solid var(--surface-muted);
  border-top-color: var(--brand);
  border-radius: 50%;
  animation: spin 0.8s linear infinite;
}

@keyframes spin {
  to {
    transform: rotate(360deg);
  }
}
</style>
