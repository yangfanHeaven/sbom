import { defineStore } from 'pinia'
import { ref } from 'vue'
import { sbomApi, importExportApi } from '../api'

export const useSbomStore = defineStore('sbom', () => {
  const sboms = ref([])
  const currentSbom = ref(null)
  const components = ref([])
  const vulnerabilities = ref([])
  const loading = ref(false)
  const pagination = ref({
    page: 0,
    size: 10,
    totalElements: 0,
    totalPages: 0
  })
  
  async function fetchSboms(page = 0, size = 10, sortBy = 'createdAt', sortDir = 'desc') {
    loading.value = true
    try {
      const response = await sbomApi.getAll(page, size, sortBy, sortDir)
      sboms.value = response.data.content
      pagination.value = {
        page: response.data.number,
        size: response.data.size,
        totalElements: response.data.totalElements,
        totalPages: response.data.totalPages
      }
    } finally {
      loading.value = false
    }
  }
  
  async function fetchSbomById(id) {
    loading.value = true
    try {
      const response = await sbomApi.getById(id)
      currentSbom.value = response.data
      return response.data
    } finally {
      loading.value = false
    }
  }
  
  async function createSbom(data) {
    const response = await sbomApi.create(data)
    return response.data
  }
  
  async function updateSbom(id, data) {
    const response = await sbomApi.update(id, data)
    return response.data
  }
  
  async function deleteSbom(id) {
    await sbomApi.delete(id)
  }
  
  async function fetchComponents(sbomId) {
    const response = await sbomApi.getComponents(sbomId)
    components.value = response.data
    return response.data
  }
  
  async function addComponent(sbomId, data) {
    const response = await sbomApi.addComponent(sbomId, data)
    components.value.push(response.data)
    return response.data
  }
  
  async function deleteComponent(componentId) {
    await sbomApi.deleteComponent(componentId)
    components.value = components.value.filter(c => c.id !== componentId)
  }
  
  async function fetchVulnerabilities(sbomId) {
    const response = await sbomApi.getVulnerabilities(sbomId)
    vulnerabilities.value = response.data
    return response.data
  }
  
  async function importSbom(file, format) {
    const response = await importExportApi.import(file, format)
    return response.data
  }
  
  async function exportSbom(id, format) {
    const response = await importExportApi.export(id, format)
    return response.data
  }
  
  return {
    sboms,
    currentSbom,
    components,
    vulnerabilities,
    loading,
    pagination,
    fetchSboms,
    fetchSbomById,
    createSbom,
    updateSbom,
    deleteSbom,
    fetchComponents,
    addComponent,
    deleteComponent,
    fetchVulnerabilities,
    importSbom,
    exportSbom
  }
})