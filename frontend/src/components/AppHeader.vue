<script setup lang="ts">
import { useRouter } from 'vue-router'
import { useAuth } from '../stores/auth'
import { useCart } from '../stores/cart'

const router = useRouter()
const auth = useAuth()
const cart = useCart()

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
        <RouterLink v-if="!auth.isAdmin.value" to="/checkout" class="cart" :class="{ filled: cart.count.value > 0 }">
          Carrinho
          <span class="badge">{{ cart.count.value }}</span>
        </RouterLink>

        <template v-if="auth.state.user">
          <div class="user">
            <span class="user-name">{{ auth.state.user.name }}</span>
            <span class="user-role">{{ auth.isAdmin.value ? 'Admin' : 'Cliente' }}</span>
          </div>
          <button class="button ghost small" @click="logout">Sair</button>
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
  gap: 24px;
  width: min(1120px, 100% - 32px);
  height: 68px;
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
  padding: 6px 14px;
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
  gap: 12px;
  margin-left: auto;
}

.cart {
  display: flex;
  align-items: center;
  gap: 8px;
  color: var(--secondary);
  font-weight: 500;
}

.cart.filled {
  color: var(--primary);
}

.badge {
  min-width: 22px;
  height: 22px;
  padding: 0 6px;
  display: grid;
  place-items: center;
  border-radius: 9999px;
  background: var(--surface-muted);
  font-size: 12px;
}

.cart.filled .badge {
  background: var(--brand);
  color: #1b100b;
}

.user {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  line-height: 1.2;
}

.user-name {
  font-weight: 600;
}

.user-role {
  font-size: 12px;
  color: var(--brand-soft);
}

@media (max-width: 760px) {
  .header-inner {
    flex-wrap: wrap;
    height: auto;
    padding: 12px 0;
    gap: 12px;
  }

  .brand span,
  .user {
    display: none;
  }

  .nav {
    order: 3;
    width: 100%;
    justify-content: center;
  }
}
</style>
