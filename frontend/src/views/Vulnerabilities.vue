<template>
  <div class="vulnerabilities">
    <div class="header">
      <h2>Vulnerability Analysis</h2>
    </div>
    
    <el-card v-if="sboms.length > 0">
      <el-select v-model="selectedSbom" placeholder="Select SBOM" @change="loadVulnerabilities" style="width: 300px; margin-bottom: 20px">
        <el-option v-for="sbom in sboms" :key="sbom.id" :label="sbom.name" :value="sbom.id" />
      </el-select>
      
      <template v-if="selectedSbom">
        <!-- Summary Stats -->
        <el-row :gutter="20" style="margin-bottom: 20px">
          <el-col :span="6">
            <el-card shadow="hover" class="stat-card">
              <div class="stat-value" style="color: #f56c6c">{{ summary.total }}</div>
              <div class="stat-label">Total Vulnerabilities</div>
            </el-card>
          </el-col>
          <el-col :span="6">
            <el-card shadow="hover" class="stat-card">
              <div class="stat-value" style="color: #f56c6c">{{ summary.critical || 0 }}</div>
              <div class="stat-label">Critical</div>
            </el-card>
          </el-col>
          <el-col :span="6">
            <el-card shadow="hover" class="stat-card">
              <div class="stat-value" style="color: #e6a23c">{{ summary.high || 0 }}</div>
              <div class="stat-label">High</div>
            </el-card>
          </el-col>
          <el-col :span="6">
            <el-card shadow="hover" class="stat-card">
              <div class="stat-value">{{ summary.averageCvss?.toFixed(1) || 0 }}</div>
              <div class="stat-label">Avg CVSS</div>
            </el-card>
          </el-col>
        </el-row>
        
        <el-table :data="vulnerabilities" style="width: 100%">
          <el-table-column prop="cveId" label="CVE ID" width="130">
            <template #default="{ row }">
              <el-link v-if="row.cveId" type="primary" :href="`https://nvd.nist.gov/vuln/detail/${row.cveId}`" target="_blank">
                {{ row.cveId }}
              </el-link>
              <span v-else>-</span>
            </template>
          </el-table-column>
          <el-table-column prop="componentName" label="Component" min-width="150" />
          <el-table-column prop="cvssScore" label="CVSS" width="80" />
          <el-table-column prop="severity" label="Severity" width="100">
            <template #default="{ row }">
              <el-tag :type="getSeverityType(row.severity)" size="small">{{ row.severity }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="description" label="Description" min-width="200" show-overflow-tooltip />
          <el-table-column prop="fixedVersion" label="Fixed In" width="100" />
          <el-table-column label="Actions" width="100" fixed="right">
            <template #default="{ row }">
              <el-button size="small" type="danger" @click="deleteVulnerability(row)">Delete</el-button>
            </template>
          </el-table-column>
        </el-table>
      </template>
      
      <el-empty v-else description="Select an SBOM to view vulnerabilities" />
    </el-card>
    
    <el-empty v-else description="No SBOMs available" />
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { sbomApi, vulnerabilityApi } from '../api'
import { ElMessage, ElMessageBox } from 'element-plus'

const sboms = ref([])
const selectedSbom = ref(null)
const vulnerabilities = ref([])
const summary = reactive({
  total: 0,
  critical: 0,
  high: 0,
  medium: 0,
  low: 0,
  averageCvss: 0
})

onMounted(async () => {
  await loadSboms()
})

async function loadSboms() {
  try {
    const response = await sbomApi.getAll(0, 100)
    sboms.value = response.data.content.filter(s => s.componentCount > 0)
    if (sboms.value.length > 0) {
      selectedSbom.value = sboms.value[0].id
      await loadVulnerabilities()
    }
  } catch (error) {
    ElMessage.error('Failed to load SBOMs')
  }
}

async function loadVulnerabilities() {
  if (!selectedSbom.value) return
  
  try {
    const [vulnResponse, summaryResponse] = await Promise.all([
      vulnerabilityApi.getBySbom(selectedSbom.value),
      vulnerabilityApi.getSummary(selectedSbom.value)
    ])
    
    vulnerabilities.value = vulnResponse.data
    
    summary.total = summaryResponse.data.total
    summary.averageCvss = summaryResponse.data.averageCvss
    summary.critical = summaryResponse.data.bySeverity?.CRITICAL || 0
    summary.high = summaryResponse.data.bySeverity?.HIGH || 0
    summary.medium = summaryResponse.data.bySeverity?.MEDIUM || 0
    summary.low = summaryResponse.data.bySeverity?.LOW || 0
  } catch (error) {
    ElMessage.error('Failed to load vulnerabilities')
  }
}

function getSeverityType(severity) {
  const map = { 'CRITICAL': 'danger', 'HIGH': 'warning', 'MEDIUM': 'info', 'LOW': 'success' }
  return map[severity] || 'info'
}

async function deleteVulnerability(row) {
  try {
    await ElMessageBox.confirm(`Delete vulnerability "${row.cveId || 'Unknown'}"?`, 'Warning', {
      confirmButtonText: 'Delete',
      cancelButtonText: 'Cancel',
      type: 'warning'
    })
    await vulnerabilityApi.delete(row.id)
    ElMessage.success('Deleted')
    await loadVulnerabilities()
  } catch (error) {
    if (error !== 'cancel') ElMessage.error('Failed to delete')
  }
}
</script>

<style scoped>
.vulnerabilities .header {
  margin-bottom: 20px;
}

.vulnerabilities .header h2 {
  margin: 0;
}

.stat-card {
  text-align: center;
}

.stat-card .stat-value {
  font-size: 32px;
  font-weight: bold;
}

.stat-card .stat-label {
  color: #909399;
  margin-top: 5px;
}
</style>