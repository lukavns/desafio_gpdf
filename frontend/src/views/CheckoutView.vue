<script setup lang="ts">
import { computed, reactive, ref } from 'vue'
import { api } from '../api'
import { ApiError } from '../api/http'
import type { Address, Order } from '../api/types'
import Skeleton from '../components/Skeleton.vue'
import StatusView from '../components/StatusView.vue'
import { useCart } from '../stores/cart'
import { formatCep, formatPrice } from '../utils/format'
import { brazilianStates } from '../utils/states'

const cart = useCart()

const address = reactive<Address>({
  cep: '',
  street: '',
  number: '',
  complement: '',
  neighborhood: '',
  city: '',
  state: '',
})

const cepStatus = ref<'idle' | 'loading' | 'found' | 'failed'>('idle')
const cepMessage = ref('')
const lookedUpCep = ref('')
const submitting = ref(false)
const error = ref('')
const fieldErrors = ref<Record<string, string>>({})
const placedOrder = ref<Order | null>(null)

const cepDigits = computed(() => address.cep.replace(/\D/g, ''))
const canSubmit = computed(() => cart.lines.length > 0 && !submitting.value)

function onCepInput(event: Event) {
  address.cep = formatCep((event.target as HTMLInputElement).value)

  if (cepDigits.value === lookedUpCep.value) return

  if (lookedUpCep.value) {
    address.street = ''
    address.neighborhood = ''
    address.city = ''
    address.state = ''
    lookedUpCep.value = ''
  }

  cepStatus.value = 'idle'
  cepMessage.value = ''
  if (cepDigits.value.length === 8) searchCep()
}

async function searchCep() {
  if (cepDigits.value.length !== 8) {
    cepStatus.value = 'failed'
    cepMessage.value = 'Digite os 8 números do CEP.'
    return
  }

  const cep = cepDigits.value
  cepStatus.value = 'loading'
  cepMessage.value = ''
  try {
    const result = await api.cep(cep)
    if (cep !== cepDigits.value) return
    address.street = result.street ?? ''
    address.neighborhood = result.neighborhood ?? ''
    address.city = result.city ?? ''
    address.state = result.state ?? ''
    lookedUpCep.value = cep
    cepStatus.value = 'found'
  } catch (err) {
    if (cep !== cepDigits.value) return
    lookedUpCep.value = ''
    cepStatus.value = 'failed'
    cepMessage.value = err instanceof ApiError ? err.message : 'Não foi possível consultar o CEP. Preencha o endereço manualmente.'
  }
}

function fieldError(name: string) {
  return fieldErrors.value[`address.${name}`]
}

async function submit() {
  submitting.value = true
  error.value = ''
  fieldErrors.value = {}

  try {
    const items = cart.lines.map((line) => ({ productId: line.product.id, quantity: line.quantity }))
    placedOrder.value = await api.createOrder(items, { ...address, cep: cepDigits.value })
    cart.clear()
  } catch (err) {
    if (err instanceof ApiError) {
      error.value = err.message
      fieldErrors.value = err.fieldErrors
      if (err.status === 409 || err.status === 400) {
        api.products().then(cart.syncProducts).catch(() => {})
      }
    } else {
      error.value = 'Não foi possível concluir o pedido.'
    }
  } finally {
    submitting.value = false
  }
}
</script>

<template>
  <main class="page">
    <template v-if="placedOrder">
      <div class="card success">
        <span class="check">✓</span>
        <p class="eyebrow">Pedido #{{ placedOrder.id }}</p>
        <h1 class="title">Pedido confirmado</h1>
        <p class="subtitle">
          {{ placedOrder.items.length }} {{ placedOrder.items.length === 1 ? 'item' : 'itens' }} ·
          total de <strong>{{ formatPrice(placedOrder.total) }}</strong>
        </p>
        <p class="subtitle">
          Entrega em {{ placedOrder.address.street }}, {{ placedOrder.address.number }} ·
          {{ placedOrder.address.city }}/{{ placedOrder.address.state }}
        </p>
        <div class="success-actions">
          <RouterLink to="/orders" class="button">Ver meus pedidos</RouterLink>
          <RouterLink to="/" class="button ghost">Continuar comprando</RouterLink>
        </div>
      </div>
    </template>

    <template v-else>
      <div class="page-header">
        <div>
          <p class="eyebrow">Finalizar</p>
          <h1 class="title">Carrinho</h1>
        </div>
      </div>

      <StatusView
        v-if="cart.lines.length === 0"
        state="empty"
        title="Carrinho vazio"
        message="Adicione produtos do catálogo para montar seu pedido."
      >
        <RouterLink to="/" class="button small">Ir para o catálogo</RouterLink>
      </StatusView>

      <form v-else class="layout" @submit.prevent="submit">
        <div class="column">
          <section class="card">
            <h2 class="section-title">Itens</h2>
            <ul class="lines">
              <li v-for="line in cart.lines" :key="line.product.id" class="line">
                <div class="line-info">
                  <strong>{{ line.product.name }}</strong>
                  <span>{{ formatPrice(line.product.price) }} · {{ line.product.stock }} em estoque</span>
                  <span v-if="line.quantity > line.product.stock" class="field-error">
                    Quantidade maior que o estoque atual
                  </span>
                </div>
                <div class="stepper">
                  <button type="button" @click="cart.setQuantity(line.product.id, line.quantity - 1)">−</button>
                  <span>{{ line.quantity }}</span>
                  <button
                    type="button"
                    :disabled="line.quantity >= line.product.stock"
                    @click="cart.setQuantity(line.product.id, line.quantity + 1)"
                  >+</button>
                </div>
              </li>
            </ul>
          </section>

          <section class="card">
            <h2 class="section-title">Endereço de entrega</h2>

            <div class="address">
              <div class="field cep">
                <label for="cep">CEP</label>
                <div class="cep-row">
                  <div class="cep-input">
                    <input
                      id="cep"
                      :value="address.cep"
                      class="input"
                      :class="{ valid: cepStatus === 'found', invalid: cepStatus === 'failed' || fieldError('cep') }"
                      inputmode="numeric"
                      placeholder="00000-000"
                      required
                      @input="onCepInput"
                    />
                    <span v-if="cepStatus === 'loading'" class="cep-icon spinner" />
                    <span v-else-if="cepStatus === 'found'" class="cep-icon found">✓</span>
                    <span v-else-if="cepStatus === 'failed'" class="cep-icon failed">!</span>
                  </div>
                  <button type="button" class="button ghost" :disabled="cepStatus === 'loading'" @click="searchCep">
                    Buscar
                  </button>
                </div>
                <span v-if="cepStatus === 'failed'" class="cep-hint failed">{{ cepMessage }}</span>
                <span v-else-if="fieldError('cep')" class="field-error">{{ fieldError('cep') }}</span>
              </div>

              <div class="field full">
                <label for="street">Rua</label>
                <Skeleton v-if="cepStatus === 'loading'" height="46px" radius="14px" />
                <input
                  v-else
                  id="street"
                  v-model="address.street"
                  class="input"
                  :class="{ invalid: fieldError('street') }"
                  placeholder="Ex: Rua do Comércio"
                />
              </div>
              <div class="field">
                <label for="number">Número</label>
                <input
                  id="number"
                  v-model="address.number"
                  class="input"
                  :class="{ invalid: fieldError('number') }"
                  placeholder="Ex: 120"
                />
                <span v-if="fieldError('number')" class="field-error">{{ fieldError('number') }}</span>
              </div>
              <div class="field">
                <label for="complement">Complemento</label>
                <input id="complement" v-model="address.complement" class="input" placeholder="Ex: Apto 12 (opcional)" />
              </div>
              <div class="field">
                <label for="neighborhood">Bairro</label>
                <Skeleton v-if="cepStatus === 'loading'" height="46px" radius="14px" />
                <input v-else id="neighborhood" v-model="address.neighborhood" class="input" placeholder="Ex: Centro" />
              </div>
              <div class="field">
                <label for="city">Cidade</label>
                <Skeleton v-if="cepStatus === 'loading'" height="46px" radius="14px" />
                <input v-else id="city" v-model="address.city" class="input" placeholder="Ex: Maceió" />
              </div>
              <div class="field">
                <label for="state">UF</label>
                <Skeleton v-if="cepStatus === 'loading'" height="46px" radius="14px" />
                <select
                  v-else
                  id="state"
                  v-model="address.state"
                  class="input"
                  :class="{ invalid: fieldError('state') }"
                  required
                >
                  <option value="" disabled>Selecione o estado</option>
                  <option v-for="state in brazilianStates" :key="state.uf" :value="state.uf">
                    {{ state.uf }} · {{ state.name }}
                  </option>
                </select>
                <span v-if="fieldError('state')" class="field-error">{{ fieldError('state') }}</span>
              </div>
            </div>
          </section>
        </div>

        <aside class="card summary">
          <p class="eyebrow">Resumo</p>
          <div v-for="line in cart.lines" :key="line.product.id" class="summary-line">
            <span>{{ line.quantity }}× {{ line.product.name }}</span>
            <span>{{ formatPrice(line.product.price * line.quantity) }}</span>
          </div>
          <div class="summary-total">
            <span>Total estimado</span>
            <strong>{{ formatPrice(cart.estimatedTotal.value) }}</strong>
          </div>
          <p class="hint">O valor final é calculado pelo servidor com os preços atuais.</p>

          <p v-if="error" class="notice error">{{ error }}</p>

          <button class="button" :disabled="!canSubmit">
            {{ submitting ? 'Enviando pedido...' : 'Confirmar pedido' }}
          </button>
        </aside>
      </form>
    </template>
  </main>
</template>

<style scoped>
.layout {
  display: grid;
  grid-template-columns: 1fr 340px;
  gap: 16px;
  align-items: start;
}

.column {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.section-title {
  font-size: 18px;
  font-weight: 600;
  margin-bottom: 16px;
}

.lines {
  list-style: none;
  margin: 0;
  padding: 0;
}

.line {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  padding: 12px 0;
  border-top: 1px solid var(--border);
}

.line:first-child {
  border-top: 0;
  padding-top: 0;
}

.line-info {
  display: flex;
  flex-direction: column;
}

.line-info span {
  font-size: 13px;
  color: var(--secondary);
}

.stepper {
  display: flex;
  align-items: center;
  gap: 4px;
  padding: 4px;
  background: var(--card-elevated);
  border: 1px solid var(--border);
  border-radius: 9999px;
}

.stepper button {
  width: 30px;
  height: 30px;
  border: 0;
  border-radius: 50%;
  background: var(--surface-muted);
  cursor: pointer;
}

.stepper button:disabled {
  opacity: 0.4;
  cursor: not-allowed;
}

.stepper span {
  min-width: 28px;
  text-align: center;
  font-weight: 600;
}

.address {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 14px;
}

.full,
.cep {
  grid-column: 1 / -1;
}

.cep-row {
  display: flex;
  gap: 8px;
}

.cep-input {
  position: relative;
  flex: 1;
  max-width: 220px;
}

.cep-input .input {
  width: 100%;
  padding-right: 42px;
}

.cep-icon {
  position: absolute;
  top: 50%;
  right: 14px;
  width: 20px;
  height: 20px;
  margin-top: -10px;
  display: grid;
  place-items: center;
  border-radius: 50%;
  font-size: 12px;
  font-weight: 700;
}

.cep-icon.found {
  background: rgba(103, 198, 106, 0.16);
  color: var(--green);
}

.cep-icon.failed {
  background: rgba(233, 161, 74, 0.16);
  color: var(--amber);
}

.cep-icon.spinner {
  border: 2px solid var(--surface-muted);
  border-top-color: var(--brand);
  animation: spin 0.8s linear infinite;
}

@keyframes spin {
  to {
    transform: rotate(360deg);
  }
}

.cep-hint {
  font-size: 12px;
}

.cep-hint.failed {
  color: var(--amber);
}

.cep-input .input.invalid {
  border-color: var(--amber);
}

.summary {
  position: sticky;
  top: 88px;
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.summary-line {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  font-size: 14px;
  color: var(--secondary);
}

.summary-total {
  display: flex;
  justify-content: space-between;
  align-items: baseline;
  padding-top: 12px;
  border-top: 1px solid var(--border);
}

.summary-total strong {
  font-size: 26px;
  color: var(--brand-soft);
}

.hint {
  font-size: 12px;
  color: var(--secondary);
}

.success {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
  max-width: 560px;
  margin: 40px auto 0;
  padding: 40px 28px;
  text-align: center;
}

.check {
  display: grid;
  place-items: center;
  width: 64px;
  height: 64px;
  margin-bottom: 8px;
  border-radius: 50%;
  background: rgba(103, 198, 106, 0.14);
  color: var(--green);
  font-size: 30px;
}

.success-actions {
  display: flex;
  gap: 10px;
  margin-top: 16px;
}

@media (max-width: 860px) {
  .layout {
    grid-template-columns: 1fr;
  }

  .summary {
    position: static;
  }
}
</style>
