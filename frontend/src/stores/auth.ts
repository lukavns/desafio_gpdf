import { computed, reactive } from 'vue'
import { api } from '../api'
import { ApiError, clearCredentials, hasCredentials, setCredentials } from '../api/http'
import type { User } from '../api/types'
import { useCart } from './cart'

const state = reactive({
  user: null as User | null,
  ready: false,
})

export function useAuth() {
  const isAdmin = computed(() => state.user?.role === 'ADMIN')
  const isClient = computed(() => state.user?.role === 'CLIENT')

  async function restore() {
    if (state.ready) return
    if (hasCredentials()) {
      try {
        state.user = await api.me()
      } catch (error) {
        if (!(error instanceof ApiError) || error.status !== 401) return
        clearCredentials()
      }
    }
    state.ready = true
  }

  async function login(username: string, password: string) {
    setCredentials(username, password)
    try {
      state.user = await api.me()
    } catch (error) {
      clearCredentials()
      if (error instanceof ApiError && error.status === 401) {
        throw new ApiError(401, 'Usuário ou senha inválidos.')
      }
      throw error
    }
  }

  function logout() {
    clearCredentials()
    state.user = null
    useCart().clear()
  }

  return { state, isAdmin, isClient, restore, login, logout }
}
