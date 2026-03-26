<template>
  <div class="sbom-list">
    <div class="header">
      <h2>SBOM Management</h2>
      <div class="actions">
        <el-button type="primary" @click="showImportDialog = true">
          <el-icon><Upload /></el-icon>
          Import SBOM
        </el-button>
        <el-button type="success" @click="showCreateDialog = true">
          <el-icon><Plus /></el-icon>
          Create SBOM
        </el-button>
      </div>
    </div>
    
    <el-card>
      <el-table :data="sbomStore.sboms" v-loading="sbomStore.loading" style="width: 100%">
        <el-table-column prop="name" label="Name" min-width="150" />
        <el-table-column prop="version" label="Version" width="100" />
        <el-table-column prop="format" label="Format" width="100" />
        <el-table-column prop="componentCount" label="Components" width="100" />
        <el-table-column prop="vulnerabilityCount" label="Vulnerabilities" width="120">
          <template #default="{ row }">
            <el-tag :type="row.vulnerabilityCount > 0 ? 'danger' : 'success'" size="small">
              {{ row.vulnerabilityCount || 0 }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="creatorUsername" label="Creator" width="120" />
        <el-table-column prop="createdAt" label="Created" width="180">
          <template #default="{ row }">
            {{ formatDate(row.createdAt) }}
          </template>
        </el-table-column>
        <el-table-column label="Actions" width="250" fixed="right">
          <template #default="{ row }">
            <el-button size="small" @click="viewDetail(row.id)">View</el-button>
            <el-button size="small" @click="viewDependencies(row.id)">Dependencies</el-button>
            <el-button size="small" type="warning" @click="exportSbom(row.id)">Export</el-button>
            <el-button size="small" type="danger" @click="confirmDelete(row)">Delete</el-button>
          </template>
        </el-table-column>
      </el-table>
      
      <el-pagination
        v-model:current-page="currentPage"
        v-model:page-size="pageSize"
        :total="sbomStore.pagination.totalElements"
        :page-sizes="[10, 20, 50]"
        layout="total, sizes, prev, pager, next"
        @size-change="handleSizeChange"
        @current-change="handlePageChange"
        style="margin-top: 20px; justify-content: center"
      />
    </el-card>
    
    <!-- Create Dialog -->
    <el-dialog v-model="showCreateDialog" title="Create New SBOM" width="500px">
      <el-form :model="createForm" :rules="rules" ref="createFormRef" label-width="100px">
        <el-form-item label="Name" prop="name">
          <el-input v-model="createForm.name" placeholder="SBOM name" />
        </el-form-item>
        <el-form-item label="Version" prop="version">
          <el-input v-model="createForm.version" placeholder="Version" />
        </el-form-item>
        <el-form-item label="Format" prop="format">
          <el-select v-model="createForm.format" placeholder="Select format">
            <el-option label="SPDX" value="SPDX" />
            <el-option label="CycloneDX" value="CYCLONEDX" />
            <el-option label="SWID" value="SWID" />
            <el-option label="JSON" value="JSON" />
          </el-select>
        </el-form-item>
        <el-form-item label="Description">
          <el-input v-model="createForm.description" type="textarea" rows="3" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showCreateDialog = false">Cancel</el-button>
        <el-button type="primary" @click="handleCreate" :loading="creating">Create</el-button>
      </template>
    </el-dialog>
    
    <!-- Import Dialog -->
    <el-dialog v-model="showImportDialog" title="Import SBOM" width="500px">
      <el-form label-width="100px">
        <el-form-item label="File">
          <el-upload
            ref="uploadRef"
            :auto-upload="false"
            :limit="1"
            :on-change="handleFileChange"
            drag
          >
            <el-icon class="el-icon--upload"><Upload /></el-icon>
            <div class="el-upload__text">Drop file here or <em>click to upload</em></div>
          </el-upload>
        </el-form-item>
        <el-form-item label="Format">
          <el-select v-model="importFormat" placeholder="Auto-detect">
            <el-option label="Auto-detect" value="" />
            <el-option label="SPDX" value="SPDX" />
            <el-option label="CycloneDX" value="CYCLONEDX" />
            <el-option label="SWID" value="SWID" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showImportDialog = false">Cancel</el-button>
        <el-button type="primary" @click="handleImport" :loading="importing">Import</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { useSbomStore } from '../stores/sbom'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Upload } from '@element-plus/icons-vue'

const router = useRouter()
const sbomStore = useSbomStore()

const currentPage = ref(1)
const pageSize = ref(10)
const showCreateDialog = ref(false)
const showImportDialog = ref(false)
const createFormRef = ref()
const uploadRef = ref()
const creating = ref(false)
const importing = ref(false)

const createForm = reactive({
  name: '',
  version: '',
  format: 'JSON',
  description: ''
})

const importFormat = ref('')
const importFile = ref(null)

const rules = {
  name: [{ required: true, message: 'Please enter name', trigger: 'blur' }],
  format: [{ required: true, message: 'Please select format', trigger: 'change' }]
}

onMounted(() => {
  loadSboms()
})

function loadSboms() {
  sbomStore.fetchSboms(currentPage.value - 1, pageSize.value)
}

function handlePageChange(page) {
  currentPage.value = page
  loadSboms()
}

function handleSizeChange(size) {
  pageSize.value = size
  loadSboms()
}

function formatDate(dateStr) {
  if (!dateStr) return '-'
  return new Date(dateStr).toLocaleString()
}

async function handleCreate() {
  const valid = await createFormRef.value.validate().catch(() => false)
  if (!valid) return
  
  creating.value = true
  try {
    await sbomStore.createSbom(createForm)
    ElMessage.success('SBOM created successfully')
    showCreateDialog.value = false
    createForm.name = ''
    createForm.version = ''
    createForm.format = 'JSON'
    createForm.description = ''
    loadSboms()
  } catch (error) {
    ElMessage.error('Failed to create SBOM')
  } finally {
    creating.value = false
  }
}

function handleFileChange(file) {
  importFile.value = file.raw
}

async function handleImport() {
  if (!importFile.value) {
    ElMessage.warning('Please select a file')
    return
  }
  
  importing.value = true
  try {
    await sbomStore.importSbom(importFile.value, importFormat.value)
    ElMessage.success('SBOM imported successfully')
    showImportDialog.value = false
    importFile.value = null
    loadSboms()
  } catch (error) {
    ElMessage.error(error.response?.data?.error || 'Failed to import SBOM')
  } finally {
    importing.value = false
  }
}

function viewDetail(id) {
  router.push(`/sbom/${id}`)
}

function viewDependencies(id) {
  router.push(`/dependencies/${id}`)
}

async function exportSbom(id) {
  try {
    const blob = await sbomStore.exportSbom(id, 'JSON')
    const url = window.URL.createObjectURL(blob)
    const a = document.createElement('a')
    a.href = url
    a.download = `sbom-${id}.json`
    a.click()
    window.URL.revokeObjectURL(url)
    ElMessage.success('SBOM exported successfully')
  } catch (error) {
    ElMessage.error('Failed to export SBOM')
  }
}

function confirmDelete(row) {
  ElMessageBox.confirm(`Are you sure to delete "${row.name}"?`, 'Warning', {
    confirmButtonText: 'Delete',
    cancelButtonText: 'Cancel',
    type: 'warning'
  }).then(async () => {
    try {
      await sbomStore.deleteSbom(row.id)
      ElMessage.success('Deleted successfully')
      loadSboms()
    } catch (error) {
      ElMessage.error('Failed to delete')
    }
  }).catch(() => {})
}
</script>

<style scoped>
.sbom-list .header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
}

.sbom-list .header h2 {
  margin: 0;
}

.sbom-list .actions {
  display: flex;
  gap: 10px;
}
</style>