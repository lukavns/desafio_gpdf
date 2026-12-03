<script setup lang="ts">
import { ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ApiError } from '../api/http'
import { useAuth } from '../stores/auth'

const auth = useAuth()
const route = useRoute()
const router = useRouter()

const username = ref('')
const password = ref('')
const loading = ref(false)
const error = ref('')

const demoUsers = [
  { username: 'maria', password: 'cliente123', label: 'Maria', role: 'Cliente' },
  { username: 'joao', password: 'cliente123', label: 'João', role: 'Cliente' },
  { username: 'admin', password: 'admin123', label: 'Administrador', role: 'Admin' },
]

function fill(user: typeof demoUsers[number]) {
  username.value = user.username
  password.value = user.password
}

async function submit() {
  loading.value = true
  error.value = ''
  try {
    await auth.login(username.value.trim(), password.value)
    const redirect = typeof route.query.redirect === 'string' ? route.query.redirect : null
    router.push(redirect ?? (auth.isAdmin.value ? '/admin/products' : '/'))
  } catch (err) {
    error.value = err instanceof ApiError ? err.message : 'Não foi possível entrar.'
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <main class="page login">
    <form class="card form" @submit.prevent="submit">
      <div>
        <p class="eyebrow">Acesso</p>
        <h1 class="title">Entrar</h1>
      </div>

      <div class="field">
        <label for="username">Usuário</label>
        <input id="username" v-model="username" class="input" autocomplete="username" required />
      </div>

      <div class="field">
        <label for="password">Senha</label>
        <input id="password" v-model="password" class="input" type="password" autocomplete="current-password" required />
      </div>

      <p v-if="error" class="notice error">{{ error }}</p>

      <button class="button" :disabled="loading">{{ loading ? 'Entrando...' : 'Entrar' }}</button>

      <div class="demo">
        <p class="eyebrow">Usuários de demonstração</p>
        <div class="demo-list">
          <button v-for="user in demoUsers" :key="user.username" type="button" class="demo-user" @click="fill(user)">
            <strong>{{ user.label }}</strong>
            <span>{{ user.username }} · {{ user.role }}</span>
          </button>
        </div>
      </div>
    </form>
  </main>
</template>

<style scoped>
.login {
  display: grid;
  place-items: center;
  min-height: calc(100vh - 68px);
}

.form {
  display: flex;
  flex-direction: column;
  gap: 18px;
  width: min(420px, 100%);
  padding: 28px;
}

.demo {
  display: flex;
  flex-direction: column;
  gap: 10px;
  padding-top: 18px;
  border-top: 1px solid var(--border);
}

.demo-list {
  display: grid;
  gap: 8px;
}

.demo-user {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 10px 14px;
  background: var(--card-elevated);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  cursor: pointer;
  text-align: left;
}

.demo-user:hover {
  border-color: var(--brand);
}

.demo-user span {
  font-size: 13px;
  color: var(--secondary);
}
</style>
