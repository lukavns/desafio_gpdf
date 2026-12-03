import { createRouter, createWebHistory } from 'vue-router'
import { useAuth } from './stores/auth'
import CatalogView from './views/CatalogView.vue'

export const router = createRouter({
  history: createWebHistory(),
  routes: [
    { path: '/', name: 'catalog', component: CatalogView },
    { path: '/login', name: 'login', component: () => import('./views/LoginView.vue') },
    { path: '/checkout', name: 'checkout', component: () => import('./views/CheckoutView.vue'), meta: { role: 'CLIENT' } },
    { path: '/orders', name: 'orders', component: () => import('./views/OrdersView.vue'), meta: { auth: true } },
    { path: '/admin/products', name: 'admin-products', component: () => import('./views/AdminProductsView.vue'), meta: { role: 'ADMIN' } },
    { path: '/:pathMatch(.*)*', redirect: '/' },
  ],
  scrollBehavior: () => ({ top: 0 }),
})

router.beforeEach(async (to) => {
  const auth = useAuth()
  await auth.restore()

  const user = auth.state.user
  const needsLogin = to.meta.auth || to.meta.role

  if (needsLogin && !user) {
    return { name: 'login', query: { redirect: to.fullPath } }
  }
  if (to.meta.role && user?.role !== to.meta.role) {
    return { name: 'catalog' }
  }
})
