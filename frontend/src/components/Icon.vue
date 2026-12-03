<script setup lang="ts">
defineProps<{
  name: 'cart' | 'logout' | 'trash' | 'minus' | 'plus' | 'image' | 'check' | 'alert' | 'pix' | 'card' | 'cash' | 'chevron' | 'pin' | 'receipt'
  size?: number
}>()
</script>

<template>
  <svg
    :width="size ?? 20"
    :height="size ?? 20"
    viewBox="0 0 24 24"
    fill="none"
    stroke="currentColor"
    stroke-width="1.8"
    stroke-linecap="round"
    stroke-linejoin="round"
    aria-hidden="true"
  >
    <template v-if="name === 'cart'">
      <circle cx="9" cy="20" r="1.4" />
      <circle cx="18" cy="20" r="1.4" />
      <path d="M2.5 3h2.6l2.4 11.2a1.8 1.8 0 0 0 1.8 1.4h8.3a1.8 1.8 0 0 0 1.8-1.4L21 7H6" />
    </template>
    <template v-else-if="name === 'logout'">
      <path d="M9 4H6a2 2 0 0 0-2 2v12a2 2 0 0 0 2 2h3" />
      <path d="M15 16l4-4-4-4" />
      <path d="M19 12H9" />
    </template>
    <template v-else-if="name === 'trash'">
      <path d="M4 7h16" />
      <path d="M9 7V4.5h6V7" />
      <path d="M6.5 7l1 12.5h9l1-12.5" />
    </template>
    <path v-else-if="name === 'minus'" d="M6 12h12" />
    <path v-else-if="name === 'plus'" d="M12 6v12M6 12h12" />
    <template v-else-if="name === 'image'">
      <rect x="3.5" y="4.5" width="17" height="15" rx="3" />
      <circle cx="9" cy="10" r="1.6" />
      <path d="M20.5 16l-4.5-4.5L7 19.5" />
    </template>
    <path v-else-if="name === 'check'" d="M5 12.5l4.5 4.5L19 7.5" />
    <template v-else-if="name === 'pix'">
      <path d="M12 3.5l8.5 8.5-8.5 8.5L3.5 12z" />
      <path d="M8.5 12l2 2 5-5" />
    </template>
    <template v-else-if="name === 'card'">
      <rect x="3" y="5.5" width="18" height="13" rx="2.5" />
      <path d="M3 10h18" />
      <path d="M7 15h3" />
    </template>
    <template v-else-if="name === 'cash'">
      <rect x="2.5" y="6.5" width="19" height="11" rx="2" />
      <circle cx="12" cy="12" r="2.5" />
      <path d="M6 9.5v.01M18 14.5v.01" />
    </template>
    <path v-else-if="name === 'chevron'" d="M6 9l6 6 6-6" />
    <template v-else-if="name === 'pin'">
      <path d="M12 21s-6.5-5.6-6.5-11a6.5 6.5 0 0 1 13 0c0 5.4-6.5 11-6.5 11z" />
      <circle cx="12" cy="10" r="2.3" />
    </template>
    <template v-else-if="name === 'receipt'">
      <path d="M6 3.5h12v17l-3-2-3 2-3-2-3 2z" />
      <path d="M9 8h6M9 12h6" />
    </template>
    <template v-else-if="name === 'alert'">
      <path d="M12 8v5" />
      <path d="M12 16.5v.01" />
    </template>
  </svg>
</template>
