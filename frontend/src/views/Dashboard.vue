<template>
  <div class="dashboard">
    <h2>Dashboard</h2>
    
    <el-row :gutter="20">
      <el-col :span="6">
        <el-card shadow="hover">
          <div class="stat-card">
            <div class="stat-icon" style="background: #409eff">
              <el-icon :size="30"><Document /></el-icon>
            </div>
            <div class="stat-content">
              <div class="stat-value">{{ stats.totalSbom }}</div>
              <div class="stat-label">Total SBOMs</div>
            </div>
          </div>
        </el-card>
      </el-col>
      
      <el-col :span="6">
        <el-card shadow="hover">
          <div class="stat-card">
            <div class="stat-icon" style="background: #67c23a">
              <el-icon :size="30"><Box /></el-icon>
            </div>
            <div class="stat-content">
              <div class="stat-value">{{ stats.totalComponents }}</div>
              <div class="stat-label">Total Components</div>
            </div>
          </div>
        </el-card>
      </el-col>
      
      <el-col :span="6">
        <el-card shadow="hover">
          <div class="stat-card">
            <div class="stat-icon" style="background: #f56c6c">
              <el-icon :size="30"><Warning /></el-icon>
            </div>
            <div class="stat-content">
              <div class="stat-value">{{ stats.totalVulnerabilities }}</div>
              <div class="stat-label">Vulnerabilities</div>
            </div>
          </div>
        </el-card>
      </el-col>
      
      <el-col :span="6">
        <el-card shadow="hover">
          <div class="stat-card">
            <div class="stat-icon" style="background: #e6a23c">
              <el-icon :size="30"><TrendCharts /></el-icon>
            </div>
            <div class="stat-content">
              <div class="stat-value">{{ stats.avgCvss.toFixed(1) }}</div>
              <div class="stat-label">Avg CVSS Score</div>
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>
    
    <el-row :gutter="20" style="margin-top: 20px">
      <el-col :span="12">
        <el-card>
          <template #header>
            <span>Recent SBOMs</span>
          </template>
          <el-table :data="recentSboms" style="width: 100%">
            <el-table-column prop="name" label="Name" />
            <el-table-column prop="format" label="Format" width="100" />
            <el-table-column prop="componentCount" label="Components" width="100" />
          </el-table>
        </el-card>
      </el-col>
      
      <el-col :span="12">
        <el-card>
          <template #header>
            <span>Vulnerability Distribution</span>
          </template>
          <div ref="pieChartRef" style="height: 300px"></div>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, onMounted, computed } from 'vue'
import { use } from 'echarts/core'
import { CanvasRenderer } from 'echarts/renderers'
import { PieChart } from 'echarts/charts'
import { TitleComponent, TooltipComponent, LegendComponent } from 'echarts/components'
import VChart from 'vue-echarts'
import { sbomApi } from '../api'
import { Document, Box, Warning, TrendCharts } from '@element-plus/icons-vue'

use([CanvasRenderer, PieChart, TitleComponent, TooltipComponent, LegendComponent])

const recentSboms = ref([])
const stats = ref({
  totalSbom: 0,
  totalComponents: 0,
  totalVulnerabilities: 0,
  avgCvss: 0
})

const pieChartRef = ref()

const pieOption = computed(() => ({
  tooltip: { trigger: 'item' },
  legend: { bottom: '0%' },
  series: [
    {
      type: 'pie',
      radius: ['40%', '70%'],
      avoidLabelOverlap: false,
      itemStyle: { borderRadius: 10, borderColor: '#fff', borderWidth: 2 },
      label: { show: false, position: 'center' },
      emphasis: { label: { show: true, fontSize: 16, fontWeight: 'bold' } },
      labelLine: { show: false },
      data: [
        { value: 0, name: 'Critical', itemStyle: { color: '#f56c6c' } },
        { value: 0, name: 'High', itemStyle: { color: '#e6a23c' } },
        { value: 0, name: 'Medium', itemStyle: { color: '#409eff' } },
        { value: 0, name: 'Low', itemStyle: { color: '#67c23a' } }
      ]
    }
  ]
}))

onMounted(async () => {
  try {
    const response = await sbomApi.getAll(0, 5, 'createdAt', 'desc')
    const sboms = response.data.content
    recentSboms.value = sboms
    stats.value.totalSbom = response.data.totalElements
    
    let totalComponents = 0
    let totalVulns = 0
    let totalCvss = 0
    let cvssCount = 0
    
    for (const sbom of sboms) {
      totalComponents += sbom.componentCount || 0
      totalVulns += sbom.vulnerabilityCount || 0
    }
    
    stats.value.totalComponents = totalComponents
    stats.value.totalVulnerabilities = totalVulns
    stats.value.avgCvss = cvssCount > 0 ? totalCvss / cvssCount : 0
  } catch (error) {
    console.error('Failed to load dashboard data', error)
  }
})
</script>

<style scoped>
.dashboard h2 {
  margin-bottom: 20px;
}

.stat-card {
  display: flex;
  align-items: center;
  gap: 15px;
}

.stat-icon {
  width: 60px;
  height: 60px;
  border-radius: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #fff;
}

.stat-value {
  font-size: 28px;
  font-weight: bold;
  color: #303133;
}

.stat-label {
  font-size: 14px;
  color: #909399;
}
</style>