<script setup lang="ts">
import { computed } from 'vue'
import { useRouter } from 'vue-router'
import { useAuth } from '../stores/auth'
import { useCart } from '../stores/cart'
import Icon from './Icon.vue'

const router = useRouter()
const auth = useAuth()
const cart = useCart()

const initials = computed(() => {
  const parts = auth.state.user?.name.split(' ') ?? []
  return parts.slice(0, 2).map((part) => part[0]).join('').toUpperCase()
})

function logout() {
  auth.logout()
  router.push({ name: 'catalog' })
}
</script>

<template>
  <header class="header">
    <div class="header-inner">
      <RouterLink to="/" class="brand">
        <img src="/favicon.svg" alt="" width="34" height="34" />
        <span>Catálogo</span>
      </RouterLink>

      <nav class="nav">
        <RouterLink to="/" class="nav-link" exact-active-class="active">Produtos</RouterLink>
        <RouterLink v-if="auth.state.user" to="/orders" class="nav-link" active-class="active">Pedidos</RouterLink>
        <RouterLink v-if="auth.isAdmin.value" to="/admin/products" class="nav-link" active-class="active">Gerenciar</RouterLink>
      </nav>

      <div class="actions">
        <RouterLink v-if="!auth.isAdmin.value" to="/checkout" class="icon-button" title="Carrinho" aria-label="Carrinho">
          <Icon name="cart" />
          <span v-if="cart.count.value > 0" class="badge">{{ cart.count.value }}</span>
        </RouterLink>

        <template v-if="auth.state.user">
          <span class="divider" />
          <div class="user">
            <span class="avatar">{{ initials }}</span>
            <div class="user-info">
              <strong>{{ auth.state.user.name }}</strong>
              <span>{{ auth.isAdmin.value ? 'Administrador' : 'Cliente' }}</span>
            </div>
          </div>
          <button class="icon-button" title="Sair" aria-label="Sair" @click="logout">
            <Icon name="logout" />
          </button>
        </template>
        <RouterLink v-else to="/login" class="button small">Entrar</RouterLink>
      </div>
    </div>
  </header>
</template>

<style scoped>
.header {
  position: sticky;
  top: 0;
  z-index: 10;
  background: rgba(14, 10, 8, 0.86);
  backdrop-filter: blur(14px);
  border-bottom: 1px solid var(--border);
}

.header-inner {
  display: flex;
  align-items: center;
  gap: 28px;
  width: min(1120px, 100% - 32px);
  height: 72px;
  margin: 0 auto;
}

.brand {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 18px;
  font-weight: 700;
}

.nav {
  display: flex;
  gap: 4px;
  padding: 4px;
  background: var(--card);
  border: 1px solid var(--border);
  border-radius: 9999px;
}

.nav-link {
  padding: 6px 16px;
  border-radius: 9999px;
  color: var(--secondary);
  font-weight: 500;
  transition: color 0.15s, background 0.15s;
}

.nav-link:hover {
  color: var(--primary);
}

.nav-link.active {
  background: var(--primary);
  color: var(--background);
}

.actions {
  display: flex;
  align-items: center;
  gap: 16px;
  margin-left: auto;
}

.icon-button {
  position: relative;
  display: grid;
  place-items: center;
  width: 42px;
  height: 42px;
  border: 1px solid var(--border);
  border-radius: 50%;
  background: var(--card);
  color: var(--primary);
  cursor: pointer;
  transition: border-color 0.15s, color 0.15s;
}

.icon-button:hover {
  border-color: var(--brand);
  color: var(--brand-soft);
}

.badge {
  position: absolute;
  top: -4px;
  right: -4px;
  min-width: 20px;
  height: 20px;
  padding: 0 5px;
  display: grid;
  place-items: center;
  border: 2px solid var(--background);
  border-radius: 9999px;
  background: var(--brand);
  color: #1b100b;
  font-size: 11px;
  font-weight: 700;
}

.divider {
  width: 1px;
  height: 28px;
  background: var(--border);
}

.user {
  display: flex;
  align-items: center;
  gap: 10px;
}

.avatar {
  display: grid;
  place-items: center;
  width: 38px;
  height: 38px;
  border-radius: 50%;
  background: var(--brand-deep);
  color: var(--brand-soft);
  font-size: 14px;
  font-weight: 600;
}

.user-info {
  display: flex;
  flex-direction: column;
  line-height: 1.25;
}

.user-info span {
  font-size: 13px;
  color: var(--secondary);
}

@media (max-width: 760px) {
  .header-inner {
    flex-wrap: wrap;
    height: auto;
    padding: 12px 0;
    gap: 12px;
  }

  .brand span,
  .user-info,
  .divider {
    display: none;
  }

  .nav {
    order: 3;
    width: 100%;
    justify-content: center;
  }
}
</style>
