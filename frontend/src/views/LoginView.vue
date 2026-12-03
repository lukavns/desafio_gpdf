<script setup lang="ts">
import { ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ApiError } from '../api/http'
import { useAuth } from '../stores/auth'
import { required, type FieldErrors } from '../utils/validation'

const auth = useAuth()
const route = useRoute()
const router = useRouter()

const username = ref('')
const password = ref('')
const loading = ref(false)
const error = ref('')
const errors = ref<FieldErrors>({})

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
  errors.value = {}
  if (!required(username.value)) errors.value.username = 'Informe o usuário'
  if (!required(password.value)) errors.value.password = 'Informe a senha'
  if (Object.keys(errors.value).length > 0) return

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
    <form class="card form" novalidate @submit.prevent="submit">
      <h1 class="title">Entrar</h1>

      <div class="field">
        <label for="username">Usuário</label>
        <input
          id="username"
          v-model="username"
          class="input"
          :class="{ invalid: errors.username }"
          autocomplete="username"
          placeholder="Seu usuário"
          @input="delete errors.username"
        />
        <span v-if="errors.username" class="field-error">{{ errors.username }}</span>
      </div>

      <div class="field">
        <label for="password">Senha</label>
        <input
          id="password"
          v-model="password"
          class="input"
          :class="{ invalid: errors.password }"
          type="password"
          autocomplete="current-password"
          placeholder="Sua senha"
          @input="delete errors.password"
        />
        <span v-if="errors.password" class="field-error">{{ errors.password }}</span>
      </div>

      <p v-if="error" class="notice error">{{ error }}</p>

      <button class="button" :disabled="loading">{{ loading ? 'Entrando...' : 'Entrar' }}</button>

      <div class="demo">
        <p class="demo-title">Contas de teste</p>
        <div class="demo-list">
          <button v-for="user in demoUsers" :key="user.username" type="button" class="demo-user" @click="fill(user)">
            <strong>{{ user.label }}</strong>
            <span>{{ user.role }}</span>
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

.demo-title {
  font-size: 14px;
  color: var(--secondary);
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
