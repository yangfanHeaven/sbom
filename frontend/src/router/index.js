import { createRouter, createWebHistory } from 'vue-router'
import { useAuthStore } from '../stores/auth'

const routes = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('../views/Login.vue')
  },
  {
    path: '/register',
    name: 'Register',
    component: () => import('../views/Register.vue')
  },
  {
    path: '/',
    component: () => import('../views/Layout.vue'),
    children: [
      {
        path: '',
        name: 'Dashboard',
        component: () => import('../views/Dashboard.vue')
      },
      {
        path: 'sbom',
        name: 'SbomList',
        component: () => import('../views/SbomList.vue')
      },
      {
        path: 'sbom/:id',
        name: 'SbomDetail',
        component: () => import('../views/SbomDetail.vue')
      },
      {
        path: 'vulnerabilities',
        name: 'Vulnerabilities',
        component: () => import('../views/Vulnerabilities.vue')
      },
      {
        path: 'dependencies/:id',
        name: 'DependencyGraph',
        component: () => import('../views/DependencyGraph.vue')
      }
    ],
    meta: { requiresAuth: true }
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

router.beforeEach((to, from, next) => {
  const authStore = useAuthStore()
  
  if (to.meta.requiresAuth && !authStore.isAuthenticated) {
    next('/login')
  } else if ((to.path === '/login' || to.path === '/register') && authStore.isAuthenticated) {
    next('/')
  } else {
    next()
  }
})

export default router