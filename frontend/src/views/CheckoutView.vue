<script setup lang="ts">
import { computed, nextTick, reactive, ref } from 'vue'
import { api } from '../api'
import { ApiError } from '../api/http'
import type { Address, Order, PaymentMethod } from '../api/types'
import Icon from '../components/Icon.vue'
import ProductImage from '../components/ProductImage.vue'
import Skeleton from '../components/Skeleton.vue'
import StatusView from '../components/StatusView.vue'
import { useCart } from '../stores/cart'
import { formatCep, formatPrice } from '../utils/format'
import { paymentLabel, paymentMethods } from '../utils/payment'
import { brazilianStates } from '../utils/states'
import { focusFirstError, required, type FieldErrors } from '../utils/validation'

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

const paymentMethod = ref<PaymentMethod | null>(null)
const paymentIcons = { PIX: 'pix', CREDIT_CARD: 'card', DEBIT_CARD: 'card', CASH: 'cash' } as const
const cepStatus = ref<'idle' | 'loading' | 'found' | 'failed'>('idle')
const cepMessage = ref('')
const lookedUpCep = ref('')
const submitting = ref(false)
const error = ref('')
const errors = ref<FieldErrors>({})
const placedOrder = ref<Order | null>(null)

const cepDigits = computed(() => address.cep.replace(/\D/g, ''))
const hasStockProblem = computed(() => cart.lines.some((line) => line.quantity > line.product.stock))

function onCepInput(event: Event) {
  address.cep = formatCep((event.target as HTMLInputElement).value)
  delete errors.value.cep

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
    for (const field of ['street', 'neighborhood', 'city', 'state']) delete errors.value[field]
  } catch (err) {
    if (cep !== cepDigits.value) return
    lookedUpCep.value = ''
    cepStatus.value = 'failed'
    cepMessage.value = err instanceof ApiError ? err.message : 'Não foi possível consultar o CEP. Preencha o endereço manualmente.'
  }
}

function clearError(field: string) {
  delete errors.value[field]
}

function validate() {
  const found: FieldErrors = {}

  if (!required(address.cep)) found.cep = 'Informe o CEP'
  else if (cepDigits.value.length !== 8) found.cep = 'O CEP precisa ter 8 números'
  if (!required(address.street)) found.street = 'Informe a rua'
  if (!required(address.number)) found.number = 'Informe o número'
  if (!required(address.neighborhood)) found.neighborhood = 'Informe o bairro'
  if (!required(address.city)) found.city = 'Informe a cidade'
  if (!required(address.state)) found.state = 'Selecione o estado'
  if (!paymentMethod.value) found.payment = 'Escolha a forma de pagamento'

  return found
}

async function submit() {
  error.value = ''
  errors.value = validate()

  if (Object.keys(errors.value).length > 0) {
    error.value = 'Preencha os campos obrigatórios.'
    await nextTick()
    focusFirstError(errors.value)
    return
  }

  submitting.value = true

  try {
    const items = cart.lines.map((line) => ({ productId: line.product.id, quantity: line.quantity }))
    placedOrder.value = await api.createOrder(items, { ...address, cep: cepDigits.value }, paymentMethod.value!)
    cart.clear()
  } catch (err) {
    if (err instanceof ApiError) {
      error.value = err.message
      errors.value = Object.fromEntries(
        Object.entries(err.fieldErrors).map(([field, message]) => [
          field === 'paymentMethod' ? 'payment' : field.replace('address.', ''),
          message,
        ]),
      )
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
        <span class="check"><Icon name="check" :size="30" /></span>
        <h1 class="title">Pedido #{{ placedOrder.id }} confirmado</h1>
        <p class="subtitle">
          {{ placedOrder.items.length }} {{ placedOrder.items.length === 1 ? 'item' : 'itens' }},
          total de <strong>{{ formatPrice(placedOrder.total) }}</strong>
        </p>
        <p class="subtitle">Pagamento: {{ paymentLabel(placedOrder.paymentMethod) }}</p>
        <p class="subtitle">
          Entrega em {{ placedOrder.address.street }}, {{ placedOrder.address.number }},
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
        <h1 class="title">Carrinho</h1>
      </div>

      <StatusView
        v-if="cart.lines.length === 0"
        state="empty"
        title="Carrinho vazio"
        message="Adicione produtos do catálogo para montar seu pedido."
      >
        <RouterLink to="/" class="button small">Ir para o catálogo</RouterLink>
      </StatusView>

      <form v-else class="layout" novalidate @submit.prevent="submit">
        <div class="column">
          <section class="card">
            <h2 class="section-title">Itens</h2>
            <ul class="lines">
              <li v-for="line in cart.lines" :key="line.product.id" class="line">
                <ProductImage :src="line.product.imageUrl" :alt="line.product.name" class="thumb" />
                <div class="line-info">
                  <strong>{{ line.product.name }}</strong>
                  <span>{{ formatPrice(line.product.price) }} cada</span>
                  <span v-if="line.quantity > line.product.stock" class="field-error">
                    Só restam {{ line.product.stock }} em estoque
                  </span>
                </div>
                <div class="stepper">
                  <button
                    type="button"
                    aria-label="Diminuir"
                    :disabled="line.quantity <= 1"
                    @click="cart.setQuantity(line.product.id, line.quantity - 1)"
                  >
                    <Icon name="minus" :size="16" />
                  </button>
                  <span>{{ line.quantity }}</span>
                  <button
                    type="button"
                    aria-label="Aumentar"
                    :disabled="line.quantity >= line.product.stock"
                    @click="cart.setQuantity(line.product.id, line.quantity + 1)"
                  >
                    <Icon name="plus" :size="16" />
                  </button>
                </div>
                <button
                  type="button"
                  class="remove"
                  title="Remover do carrinho"
                  aria-label="Remover do carrinho"
                  @click="cart.setQuantity(line.product.id, 0)"
                >
                  <Icon name="trash" :size="18" />
                </button>
              </li>
            </ul>
          </section>

          <section class="card">
            <h2 class="section-title">Endereço de entrega</h2>
            <p class="legend">Campos com <span class="required">*</span> são obrigatórios.</p>

            <div class="address">
              <div class="field cep">
                <label for="cep">CEP <span class="required">*</span></label>
                <div class="cep-row">
                  <div class="cep-input">
                    <input
                      id="cep"
                      :value="address.cep"
                      class="input"
                      :class="{ valid: cepStatus === 'found', warning: cepStatus === 'failed', invalid: errors.cep }"
                      inputmode="numeric"
                      placeholder="00000-000"
                      @input="onCepInput"
                    />
                    <span v-if="cepStatus === 'loading'" class="cep-icon spinner" />
                    <span v-else-if="cepStatus === 'found'" class="cep-icon found"><Icon name="check" :size="14" /></span>
                    <span v-else-if="cepStatus === 'failed'" class="cep-icon failed"><Icon name="alert" :size="14" /></span>
                  </div>
                  <button type="button" class="button ghost" :disabled="cepStatus === 'loading'" @click="searchCep">
                    Buscar
                  </button>
                </div>
                <span v-if="errors.cep" class="field-error">{{ errors.cep }}</span>
                <span v-else-if="cepStatus === 'failed'" class="cep-hint">{{ cepMessage }}</span>
              </div>

              <div class="field full">
                <label for="street">Rua <span class="required">*</span></label>
                <Skeleton v-if="cepStatus === 'loading'" height="46px" radius="14px" />
                <input
                  v-else
                  id="street"
                  v-model="address.street"
                  class="input"
                  :class="{ invalid: errors.street }"
                  placeholder="Ex: Rua do Comércio"
                  @input="clearError('street')"
                />
                <span v-if="errors.street" class="field-error">{{ errors.street }}</span>
              </div>

              <div class="field">
                <label for="number">Número <span class="required">*</span></label>
                <input
                  id="number"
                  v-model="address.number"
                  class="input"
                  :class="{ invalid: errors.number }"
                  placeholder="Ex: 120"
                  @input="clearError('number')"
                />
                <span v-if="errors.number" class="field-error">{{ errors.number }}</span>
              </div>

              <div class="field">
                <label for="complement">Complemento <span class="optional">(opcional)</span></label>
                <input id="complement" v-model="address.complement" class="input" placeholder="Ex: Apto 12" />
              </div>

              <div class="field">
                <label for="neighborhood">Bairro <span class="required">*</span></label>
                <Skeleton v-if="cepStatus === 'loading'" height="46px" radius="14px" />
                <input
                  v-else
                  id="neighborhood"
                  v-model="address.neighborhood"
                  class="input"
                  :class="{ invalid: errors.neighborhood }"
                  placeholder="Ex: Centro"
                  @input="clearError('neighborhood')"
                />
                <span v-if="errors.neighborhood" class="field-error">{{ errors.neighborhood }}</span>
              </div>

              <div class="field">
                <label for="city">Cidade <span class="required">*</span></label>
                <Skeleton v-if="cepStatus === 'loading'" height="46px" radius="14px" />
                <input
                  v-else
                  id="city"
                  v-model="address.city"
                  class="input"
                  :class="{ invalid: errors.city }"
                  placeholder="Ex: Maceió"
                  @input="clearError('city')"
                />
                <span v-if="errors.city" class="field-error">{{ errors.city }}</span>
              </div>

              <div class="field">
                <label for="state">Estado <span class="required">*</span></label>
                <Skeleton v-if="cepStatus === 'loading'" height="46px" radius="14px" />
                <select
                  v-else
                  id="state"
                  v-model="address.state"
                  class="input"
                  :class="{ invalid: errors.state, empty: !address.state }"
                  @change="clearError('state')"
                >
                  <option value="" disabled>Selecione</option>
                  <option v-for="state in brazilianStates" :key="state.uf" :value="state.uf">
                    {{ state.name }} ({{ state.uf }})
                  </option>
                </select>
                <span v-if="errors.state" class="field-error">{{ errors.state }}</span>
              </div>
            </div>
          </section>

          <section class="card">
            <h2 class="section-title">Pagamento <span class="required">*</span></h2>
            <div id="payment" class="payment-options" tabindex="-1">
              <label
                v-for="method in paymentMethods"
                :key="method.value"
                class="payment-option"
                :class="{ selected: paymentMethod === method.value, invalid: errors.payment }"
              >
                <input v-model="paymentMethod" type="radio" name="payment" :value="method.value" @change="clearError('payment')" />
                <span class="payment-icon"><Icon :name="paymentIcons[method.value]" /></span>
                <span class="payment-text">
                  <strong>{{ method.label }}</strong>
                  <span>{{ method.hint }}</span>
                </span>
              </label>
            </div>
            <span v-if="errors.payment" class="field-error">{{ errors.payment }}</span>
          </section>
        </div>

        <aside class="card summary">
          <h2 class="section-title">Resumo</h2>
          <div v-for="line in cart.lines" :key="line.product.id" class="summary-line">
            <span>{{ line.quantity }}x {{ line.product.name }}</span>
            <span>{{ formatPrice(line.product.price * line.quantity) }}</span>
          </div>
          <div class="summary-total">
            <span>Total</span>
            <strong>{{ formatPrice(cart.estimatedTotal.value) }}</strong>
          </div>

          <p v-if="error" class="notice error">{{ error }}</p>

          <button class="button" :disabled="submitting || hasStockProblem">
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

.section-title .required {
  color: var(--brand);
}

.payment-options {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 10px;
  outline: none;
}

.payment-option {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 14px;
  background: var(--card-elevated);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  cursor: pointer;
  transition: border-color 0.15s, background 0.15s;
}

.payment-option:hover {
  border-color: #4a372e;
}

.payment-option.invalid {
  border-color: rgba(255, 107, 95, 0.5);
}

.payment-option.selected {
  border-color: var(--brand);
  background: rgba(213, 138, 69, 0.08);
}

.payment-option input {
  position: absolute;
  opacity: 0;
  pointer-events: none;
}

.payment-icon {
  display: grid;
  place-items: center;
  width: 40px;
  height: 40px;
  border-radius: 12px;
  background: var(--surface-muted);
  color: var(--secondary);
}

.payment-option.selected .payment-icon {
  background: var(--brand);
  color: #1b100b;
}

.payment-text {
  display: flex;
  flex-direction: column;
  line-height: 1.3;
}

.payment-text span {
  font-size: 13px;
  color: var(--secondary);
}

.payment-options + .field-error {
  display: block;
  margin-top: 10px;
}

.legend {
  margin: -8px 0 18px;
  font-size: 14px;
  color: var(--secondary);
}

.legend .required {
  color: var(--brand);
}

.lines {
  list-style: none;
  margin: 0;
  padding: 0;
}

.line {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 12px 0;
  border-top: 1px solid var(--border);
}

.line:first-child {
  border-top: 0;
  padding-top: 0;
}

.thumb {
  flex-shrink: 0;
  width: 56px;
  height: 56px;
  border-radius: 12px;
}

.line-info {
  display: flex;
  flex: 1;
  flex-direction: column;
}

.line-info span {
  font-size: 14px;
  color: var(--secondary);
}

.line-info .field-error {
  color: var(--red);
  font-size: 12px;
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
  display: grid;
  place-items: center;
  width: 30px;
  height: 30px;
  border: 0;
  border-radius: 50%;
  background: var(--surface-muted);
  cursor: pointer;
}

.stepper button:disabled {
  opacity: 0.35;
  cursor: not-allowed;
}

.stepper span {
  min-width: 28px;
  text-align: center;
  font-weight: 600;
}

.remove {
  display: grid;
  place-items: center;
  width: 36px;
  height: 36px;
  border: 0;
  border-radius: 50%;
  background: transparent;
  color: var(--secondary);
  cursor: pointer;
  transition: color 0.15s, background 0.15s;
}

.remove:hover {
  background: rgba(255, 107, 95, 0.12);
  color: var(--red);
}

.address {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 16px;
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

.input.warning {
  border-color: var(--amber);
}

select.input.empty {
  color: #6f6058;
}

.cep-icon {
  position: absolute;
  top: 50%;
  right: 14px;
  width: 22px;
  height: 22px;
  margin-top: -11px;
  display: grid;
  place-items: center;
  border-radius: 50%;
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
  width: 18px;
  height: 18px;
  margin-top: -9px;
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
  color: var(--amber);
}

.summary {
  position: sticky;
  top: 92px;
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.summary .section-title {
  margin-bottom: 4px;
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
  margin-bottom: 4px;
  border-top: 1px solid var(--border);
}

.summary-total strong {
  font-size: 26px;
  color: var(--brand-soft);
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

.success .title {
  font-size: 30px;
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
