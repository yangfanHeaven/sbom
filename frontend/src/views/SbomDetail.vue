<template>
  <div class="sbom-detail">
    <div class="header">
      <el-button @click="$router.push('/sbom')" size="small">
        <el-icon><ArrowLeft /></el-icon>
        Back
      </el-button>
      <h2>{{ sbom?.name }}</h2>
      <el-button type="warning" @click="showExportDialog = true">Export</el-button>
    </div>
    
    <el-row :gutter="20">
      <el-col :span="8">
        <el-card>
          <template #header>
            <span>SBOM Information</span>
          </template>
          <el-descriptions :column="1" border>
            <el-descriptions-item label="Name">{{ sbom?.name }}</el-descriptions-item>
            <el-descriptions-item label="Version">{{ sbom?.version || '-' }}</el-descriptions-item>
            <el-descriptions-item label="Format">{{ sbom?.format }}</el-descriptions-item>
            <el-descriptions-item label="Creator">{{ sbom?.creatorUsername }}</el-descriptions-item>
            <el-descriptions-item label="Created">{{ formatDate(sbom?.createdAt) }}</el-descriptions-item>
            <el-descriptions-item label="Description">{{ sbom?.description || '-' }}</el-descriptions-item>
          </el-descriptions>
        </el-card>
      </el-col>
      
      <el-col :span="16">
        <el-card>
          <template #header>
            <div class="card-header">
              <span>Components ({{ components.length }})</span>
              <el-button type="primary" size="small" @click="showAddComponent = true">
                <el-icon><Plus /></el-icon>
                Add Component
              </el-button>
            </div>
          </template>
          <el-table :data="components" style="width: 100%">
            <el-table-column prop="name" label="Name" min-width="150" />
            <el-table-column prop="version" label="Version" width="100" />
            <el-table-column prop="supplier" label="Supplier" width="120" />
            <el-table-column prop="license" label="License" width="120" />
            <el-table-column prop="vulnerabilityCount" label="Vulns" width="80">
              <template #default="{ row }">
                <el-tag :type="row.vulnerabilityCount > 0 ? 'danger' : 'success'" size="small">
                  {{ row.vulnerabilityCount }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="Actions" width="150" fixed="right">
              <template #default="{ row }">
                <el-button size="small" @click="viewComponentVulns(row)">Vulns</el-button>
                <el-button size="small" type="danger" @click="deleteComponent(row)">Delete</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-card>
      </el-col>
    </el-row>
    
    <!-- Add Component Dialog -->
    <el-dialog v-model="showAddComponent" title="Add Component" width="500px">
      <el-form :model="componentForm" :rules="componentRules" ref="componentFormRef" label-width="100px">
        <el-form-item label="Name" prop="name">
          <el-input v-model="componentForm.name" placeholder="Component name" />
        </el-form-item>
        <el-form-item label="Version" prop="version">
          <el-input v-model="componentForm.version" placeholder="Version" />
        </el-form-item>
        <el-form-item label="Supplier">
          <el-input v-model="componentForm.supplier" placeholder="Supplier" />
        </el-form-item>
        <el-form-item label="License">
          <el-input v-model="componentForm.license" placeholder="License" />
        </el-form-item>
        <el-form-item label="PURL">
          <el-input v-model="componentForm.purl" placeholder="Package URL" />
        </el-form-item>
        <el-form-item label="CPE">
          <el-input v-model="componentForm.cpe" placeholder="Common Platform Enumeration" />
        </el-form-item>
        <el-form-item label="Description">
          <el-input v-model="componentForm.description" type="textarea" rows="2" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showAddComponent = false">Cancel</el-button>
        <el-button type="primary" @click="handleAddComponent" :loading="adding">Add</el-button>
      </template>
    </el-dialog>
    
    <!-- Export Dialog -->
    <el-dialog v-model="showExportDialog" title="Export SBOM" width="400px">
      <el-form label-width="80px">
        <el-form-item label="Format">
          <el-select v-model="exportFormat" placeholder="Select format">
            <el-option label="JSON" value="JSON" />
            <el-option label="SPDX" value="SPDX" />
            <el-option label="CycloneDX" value="CYCLONEDX" />
            <el-option label="SWID" value="SWID" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showExportDialog = false">Cancel</el-button>
        <el-button type="primary" @click="handleExport">Export</el-button>
      </template>
    </el-dialog>
    
    <!-- Vulnerabilities Dialog -->
    <el-dialog v-model="showVulnDialog" title="Component Vulnerabilities" width="600px">
      <el-table :data="componentVulnerabilities" v-if="componentVulnerabilities.length > 0">
        <el-table-column prop="cveId" label="CVE ID" width="130" />
        <el-table-column prop="cvssScore" label="CVSS" width="80" />
        <el-table-column prop="severity" label="Severity" width="100">
          <template #default="{ row }">
            <el-tag :type="getSeverityType(row.severity)" size="small">{{ row.severity }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="fixedVersion" label="Fixed In" width="100" />
      </el-table>
      <el-empty v-else description="No vulnerabilities found" />
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useSbomStore } from '../stores/sbom'
import { vulnerabilityApi, importExportApi } from '../api'
import { ElMessage, ElMessageBox } from 'element-plus'
import { ArrowLeft, Plus } from '@element-plus/icons-vue'

const route = useRoute()
const router = useRouter()
const sbomStore = useSbomStore()

const sbomId = route.params.id
const sbom = ref(null)
const components = ref([])
const showAddComponent = ref(false)
const showExportDialog = ref(false)
const showVulnDialog = ref(false)
const componentVulnerabilities = ref([])
const adding = ref(false)
const exportFormat = ref('JSON')

const componentFormRef = ref()
const componentForm = reactive({
  name: '',
  version: '',
  supplier: '',
  license: '',
  purl: '',
  cpe: '',
  description: ''
})

const componentRules = {
  name: [{ required: true, message: 'Please enter name', trigger: 'blur' }]
}

onMounted(async () => {
  await loadData()
})

async function loadData() {
  try {
    sbom.value = await sbomStore.fetchSbomById(sbomId)
    components.value = await sbomStore.fetchComponents(sbomId)
  } catch (error) {
    ElMessage.error('Failed to load SBOM details')
  }
}

function formatDate(dateStr) {
  if (!dateStr) return '-'
  return new Date(dateStr).toLocaleString()
}

async function handleAddComponent() {
  const valid = await componentFormRef.value.validate().catch(() => false)
  if (!valid) return
  
  adding.value = true
  try {
    await sbomStore.addComponent(sbomId, componentForm)
    ElMessage.success('Component added')
    showAddComponent.value = false
    Object.keys(componentForm).forEach(key => componentForm[key] = '')
    components.value = await sbomStore.fetchComponents(sbomId)
  } catch (error) {
    ElMessage.error('Failed to add component')
  } finally {
    adding.value = false
  }
}

async function deleteComponent(row) {
  try {
    await ElMessageBox.confirm(`Delete component "${row.name}"?`, 'Warning', {
      confirmButtonText: 'Delete',
      cancelButtonText: 'Cancel',
      type: 'warning'
    })
    await sbomStore.deleteComponent(row.id)
    ElMessage.success('Deleted')
    components.value = await sbomStore.fetchComponents(sbomId)
  } catch (error) {
    if (error !== 'cancel') ElMessage.error('Failed to delete')
  }
}

async function viewComponentVulns(row) {
  try {
    const response = await vulnerabilityApi.getByComponent(row.id)
    componentVulnerabilities.value = response.data
    showVulnDialog.value = true
  } catch (error) {
    ElMessage.error('Failed to load vulnerabilities')
  }
}

function getSeverityType(severity) {
  const map = { 'CRITICAL': 'danger', 'HIGH': 'warning', 'MEDIUM': 'info', 'LOW': 'success' }
  return map[severity] || 'info'
}

async function handleExport() {
  try {
    const response = await importExportApi.export(sbomId, exportFormat.value)
    const blob = new Blob([response.data], { type: 'text/plain' })
    const url = window.URL.createObjectURL(blob)
    const a = document.createElement('a')
    a.href = url
    a.download = `sbom-${sbomId}.${exportFormat.value.toLowerCase()}`
    a.click()
    window.URL.revokeObjectURL(url)
    ElMessage.success('Exported successfully')
    showExportDialog.value = false
  } catch (error) {
    ElMessage.error('Failed to export')
  }
}
</script>

<style scoped>
.sbom-detail .header {
  display: flex;
  align-items: center;
  gap: 20px;
  margin-bottom: 20px;
}

.sbom-detail .header h2 {
  margin: 0;
  flex: 1;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
</style>