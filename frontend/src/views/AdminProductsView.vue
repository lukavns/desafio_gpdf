<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { api } from '../api'
import { ApiError } from '../api/http'
import type { Product } from '../api/types'
import ProductImage from '../components/ProductImage.vue'
import Skeleton from '../components/Skeleton.vue'
import StatusView from '../components/StatusView.vue'
import { formatPrice } from '../utils/format'
import { focusFirstError, required, type FieldErrors } from '../utils/validation'

const products = ref<Product[]>([])
const loading = ref(true)
const error = ref('')
const feedback = ref('')

const editing = ref<Product | null>(null)
const formOpen = ref(false)
const saving = ref(false)
const formError = ref('')
const fieldErrors = ref<FieldErrors>({})
const form = reactive({ name: '', description: '', price: '', stock: '', imageUrl: '', active: true })

const activeCount = computed(() => products.value.filter((product) => product.active).length)

async function load() {
  loading.value = true
  error.value = ''
  try {
    products.value = await api.products(true)
  } catch (err) {
    error.value = err instanceof ApiError ? err.message : 'Não foi possível carregar os produtos.'
  } finally {
    loading.value = false
  }
}

function openForm(product: Product | null) {
  editing.value = product
  form.name = product?.name ?? ''
  form.description = product?.description ?? ''
  form.price = product ? String(product.price) : ''
  form.stock = product ? String(product.stock) : ''
  form.imageUrl = product?.imageUrl ?? ''
  form.active = product?.active ?? true
  formError.value = ''
  fieldErrors.value = {}
  formOpen.value = true
}

function toNumber(value: string) {
  return value.trim() === '' ? null : Number(value.replace(',', '.'))
}

function validate() {
  const found: FieldErrors = {}
  const price = toNumber(form.price)
  const stock = toNumber(form.stock)

  if (!required(form.name)) found.name = 'Informe o nome'
  if (price === null) found.price = 'Informe o preço'
  else if (Number.isNaN(price) || price < 0) found.price = 'Preço inválido'
  if (stock === null) found.stock = 'Informe o estoque'
  else if (!Number.isInteger(stock) || stock < 0) found.stock = 'Use um número inteiro a partir de 0'

  return found
}

async function save() {
  formError.value = ''
  fieldErrors.value = validate()

  if (Object.keys(fieldErrors.value).length > 0) {
    focusFirstError(fieldErrors.value)
    return
  }

  saving.value = true

  const input = {
    name: form.name,
    description: form.description,
    price: toNumber(form.price),
    stock: toNumber(form.stock),
    imageUrl: form.imageUrl,
    active: form.active,
  }

  try {
    if (editing.value) {
      await api.updateProduct(editing.value.id, input)
      feedback.value = `${input.name} atualizado.`
    } else {
      await api.createProduct(input)
      feedback.value = `${input.name} criado.`
    }
    formOpen.value = false
    await load()
  } catch (err) {
    formError.value = err instanceof ApiError ? err.message : 'Não foi possível salvar.'
    if (err instanceof ApiError) fieldErrors.value = err.fieldErrors
  } finally {
    saving.value = false
  }
}

async function deactivate(product: Product) {
  if (!confirm(`Desativar ${product.name}? Ele deixa de aparecer no catálogo.`)) return
  try {
    await api.deactivateProduct(product.id)
    feedback.value = `${product.name} desativado.`
    await load()
  } catch (err) {
    error.value = err instanceof ApiError ? err.message : 'Não foi possível desativar.'
  }
}

onMounted(load)
</script>

<template>
  <main class="page">
    <div class="page-header">
      <div>
        <h1 class="title">Gerenciar produtos</h1>
        <Skeleton v-if="loading" width="170px" height="14px" class="skeleton-gap" />
        <p v-else class="subtitle">{{ activeCount }} ativos de {{ products.length }} cadastrados</p>
      </div>
      <button class="button" @click="openForm(null)">Novo produto</button>
    </div>

    <p v-if="feedback" class="notice success feedback">{{ feedback }}</p>

    <StatusView v-if="error" state="error" title="Ops" :message="error" @retry="load" />
    <StatusView v-else-if="!loading && products.length === 0" state="empty" title="Nenhum produto" message="Cadastre o primeiro produto do catálogo." />

    <div v-else class="card table-wrap">
      <table>
        <thead>
          <tr>
            <th>Produto</th>
            <th>Preço</th>
            <th>Estoque</th>
            <th>Status</th>
            <th />
          </tr>
        </thead>
        <tbody>
          <template v-if="loading">
            <tr v-for="index in 6" :key="index">
              <td>
                <div class="product-cell">
                  <Skeleton width="48px" height="48px" radius="10px" />
                  <div>
                    <Skeleton width="180px" height="16px" />
                    <Skeleton width="240px" height="12px" class="skeleton-gap" />
                  </div>
                </div>
              </td>
              <td><Skeleton width="70px" /></td>
              <td><Skeleton width="30px" /></td>
              <td><Skeleton width="60px" height="28px" radius="9999px" /></td>
              <td>
                <div class="row-actions">
                  <Skeleton width="64px" height="34px" radius="9999px" />
                  <Skeleton width="86px" height="34px" radius="9999px" />
                </div>
              </td>
            </tr>
          </template>
          <template v-else>
            <tr v-for="product in products" :key="product.id" :class="{ inactive: !product.active }">
              <td>
                <div class="product-cell">
                  <ProductImage :src="product.imageUrl" :alt="product.name" class="thumb" />
                  <div>
                    <strong>{{ product.name }}</strong>
                    <span class="description">{{ product.description }}</span>
                  </div>
                </div>
              </td>
              <td>{{ formatPrice(product.price) }}</td>
              <td>{{ product.stock }}</td>
              <td>
                <span class="pill" :class="product.active ? 'success' : 'muted'">
                  {{ product.active ? 'Ativo' : 'Inativo' }}
                </span>
              </td>
              <td>
                <div class="row-actions">
                  <button class="button ghost small" @click="openForm(product)">Editar</button>
                  <button v-if="product.active" class="button danger small" @click="deactivate(product)">Desativar</button>
                </div>
              </td>
            </tr>
          </template>
        </tbody>
      </table>
    </div>

    <div v-if="formOpen" class="overlay" @click.self="formOpen = false">
      <form class="card modal" novalidate @submit.prevent="save">
        <h2>{{ editing ? 'Editar produto' : 'Novo produto' }}</h2>

        <div class="field">
          <label for="name">Nome <span class="required">*</span></label>
          <input
            id="name"
            v-model="form.name"
            class="input"
            :class="{ invalid: fieldErrors.name }"
            placeholder="Ex: Cookie de aveia"
            @input="delete fieldErrors.name"
          />
          <span v-if="fieldErrors.name" class="field-error">{{ fieldErrors.name }}</span>
        </div>

        <div class="field">
          <label for="description">Descrição <span class="optional">(opcional)</span></label>
          <textarea id="description" v-model="form.description" class="input" placeholder="Ex: Com passas e canela" />
        </div>

        <div class="row">
          <div class="field">
            <label for="price">Preço (R$) <span class="required">*</span></label>
            <input
              id="price"
              v-model="form.price"
              class="input"
              inputmode="decimal"
              :class="{ invalid: fieldErrors.price }"
              placeholder="Ex: 9,90"
              @input="delete fieldErrors.price"
            />
            <span v-if="fieldErrors.price" class="field-error">{{ fieldErrors.price }}</span>
          </div>
          <div class="field">
            <label for="stock">Estoque <span class="required">*</span></label>
            <input
              id="stock"
              v-model="form.stock"
              class="input"
              inputmode="numeric"
              :class="{ invalid: fieldErrors.stock }"
              placeholder="Ex: 20"
              @input="delete fieldErrors.stock"
            />
            <span v-if="fieldErrors.stock" class="field-error">{{ fieldErrors.stock }}</span>
          </div>
        </div>

        <div class="field">
          <label for="imageUrl">Link da imagem <span class="optional">(opcional)</span></label>
          <div class="image-row">
            <ProductImage :src="form.imageUrl || null" alt="" class="preview" />
            <input
              id="imageUrl"
              v-model="form.imageUrl"
              class="input"
              :class="{ invalid: fieldErrors.imageUrl }"
              placeholder="https://... ou /products/arquivo.jpg"
            />
          </div>
          <span v-if="fieldErrors.imageUrl" class="field-error">{{ fieldErrors.imageUrl }}</span>
        </div>

        <label v-if="editing" class="toggle">
          <input v-model="form.active" type="checkbox" />
          Produto ativo no catálogo
        </label>

        <p v-if="formError" class="notice error">{{ formError }}</p>

        <div class="modal-actions">
          <button type="button" class="button ghost" @click="formOpen = false">Cancelar</button>
          <button class="button" :disabled="saving">{{ saving ? 'Salvando...' : 'Salvar' }}</button>
        </div>
      </form>
    </div>
  </main>
</template>

<style scoped>
.feedback {
  margin-bottom: 16px;
}

.table-wrap {
  padding: 0;
  overflow-x: auto;
}

table {
  width: 100%;
  border-collapse: collapse;
}

th {
  padding: 14px 20px;
  text-align: left;
  font-size: 13px;
  font-weight: 500;
  color: var(--secondary);
  border-bottom: 1px solid var(--border);
}

td {
  padding: 14px 20px;
  border-bottom: 1px solid var(--border);
  vertical-align: middle;
}

tbody tr:last-child td {
  border-bottom: 0;
}

tr.inactive td {
  opacity: 0.55;
}

.description {
  display: block;
  max-width: 360px;
  font-size: 13px;
  color: var(--secondary);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.skeleton-gap {
  margin-top: 8px;
}

.product-cell {
  display: flex;
  align-items: center;
  gap: 14px;
}

.thumb {
  flex-shrink: 0;
  width: 48px;
  height: 48px;
  border-radius: 10px;
}

.image-row {
  display: flex;
  gap: 10px;
}

.image-row .input {
  flex: 1;
  min-width: 0;
}

.preview {
  flex-shrink: 0;
  width: 46px;
  height: 46px;
  border-radius: 12px;
}

.row-actions {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
}

.overlay {
  position: fixed;
  inset: 0;
  z-index: 20;
  display: grid;
  place-items: center;
  padding: 16px;
  background: var(--overlay);
}

.modal {
  display: flex;
  flex-direction: column;
  gap: 16px;
  width: min(480px, 100%);
  padding: 28px;
  box-shadow: var(--shadow-card);
}

.modal h2 {
  font-size: 22px;
}

.row {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 12px;
}

.toggle {
  display: flex;
  align-items: center;
  gap: 10px;
  color: var(--secondary);
}

.toggle input {
  accent-color: var(--brand);
  width: 18px;
  height: 18px;
}

.modal-actions {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
}
</style>
