import axios from 'axios'
import { useAuthStore } from '../stores/auth'
import router from '../router'

const api = axios.create({
  baseURL: '/api',
  timeout: 10000
})

api.interceptors.request.use(
  config => {
    const authStore = useAuthStore()
    if (authStore.token) {
      config.headers.Authorization = `Bearer ${authStore.token}`
    }
    return config
  },
  error => Promise.reject(error)
)

api.interceptors.response.use(
  response => response,
  error => {
    if (error.response?.status === 401) {
      const authStore = useAuthStore()
      authStore.logout()
      router.push('/login')
    }
    return Promise.reject(error)
  }
)

export default api

// Auth API
export const authApi = {
  login: (data) => api.post('/auth/login', data),
  register: (data) => api.post('/auth/register', data),
  me: () => api.get('/auth/me')
}

// SBOM API
export const sbomApi = {
  getAll: (page = 0, size = 10, sortBy = 'createdAt', sortDir = 'desc') => 
    api.get('/sbom', { params: { page, size, sortBy, sortDir } }),
  
  getById: (id) => api.get(`/sbom/${id}`),
  
  create: (data) => api.post('/sbom', data),
  
  update: (id, data) => api.put(`/sbom/${id}`, data),
  
  delete: (id) => api.delete(`/sbom/${id}`),
  
  getComponents: (id) => api.get(`/sbom/${id}/components`),
  
  addComponent: (sbomId, data) => api.post(`/sbom/${sbomId}/components`, data),
  
  deleteComponent: (componentId) => api.delete(`/sbom/components/${componentId}`),
  
  getVulnerabilities: (id) => api.get(`/sbom/${id}/vulnerabilities`)
}

// Import/Export API
export const importExportApi = {
  import: (file, format) => {
    const formData = new FormData()
    formData.append('file', file)
    if (format) formData.append('format', format)
    return api.post('/sbom/import', formData, {
      headers: { 'Content-Type': 'multipart/form-data' }
    })
  },
  
  export: (id, format) => api.get(`/sbom/${id}/export`, { 
    params: { format },
    responseType: 'blob'
  })
}

// Vulnerability API
export const vulnerabilityApi = {
  getBySbom: (sbomId) => api.get(`/sbom/${sbomId}/vulnerabilities`),
  
  getByComponent: (componentId) => api.get(`/components/${componentId}/vulnerabilities`),
  
  add: (componentId, data) => api.post(`/components/${componentId}/vulnerabilities`, data),
  
  delete: (id) => api.delete(`/vulnerabilities/${id}`),
  
  getSummary: (sbomId) => api.get(`/sbom/${sbomId}/vulnerability-summary`)
}

// Dependency API
export const dependencyApi = {
  getTree: (id) => api.get(`/sbom/${id}/dependency-tree`),
  
  getGraph: (id) => api.get(`/sbom/${id}/dependency-graph`)
}