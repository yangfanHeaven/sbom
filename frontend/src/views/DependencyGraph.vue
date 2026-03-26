<template>
  <div class="dependency-graph">
    <div class="header">
      <el-button @click="$router.push('/sbom')" size="small">
        <el-icon><ArrowLeft /></el-icon>
        Back
      </el-button>
      <h2>Dependency Visualization</h2>
    </div>
    
    <el-card>
      <el-row :gutter="20">
        <el-col :span="4">
          <el-radio-group v-model="viewMode" @change="loadGraph">
            <el-radio-button label="graph">Graph View</el-radio-button>
            <el-radio-button label="tree">Tree View</el-radio-button>
          </el-radio-group>
        </el-col>
      </el-row>
      
      <div ref="chartRef" style="height: 600px; margin-top: 20px"></div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted } from 'vue'
import { useRoute } from 'vue-router'
import { dependencyApi } from '../api'
import { ElMessage } from 'element-plus'
import * as echarts from 'echarts'

const route = useRoute()
const sbomId = route.params.id

const chartRef = ref()
const viewMode = ref('graph')
let chart = null

onMounted(async () => {
  await loadGraph()
  window.addEventListener('resize', handleResize)
})

onUnmounted(() => {
  window.removeEventListener('resize', handleResize)
  if (chart) {
    chart.dispose()
  }
})

function handleResize() {
  if (chart) {
    chart.resize()
  }
}

async function loadGraph() {
  try {
    const response = await dependencyApi.getGraph(sbomId)
    const data = response.data
    
    if (viewMode.value === 'graph') {
      renderGraph(data)
    } else {
      renderTree(data)
    }
  } catch (error) {
    ElMessage.error('Failed to load dependency data')
  }
}

function renderGraph(data) {
  if (!chartRef.value) return
  
  if (chart) {
    chart.dispose()
  }
  
  chart = echarts.init(chartRef.value)
  
  const nodes = data.nodes || []
  const edges = data.edges || []
  
  const graphData = nodes.map(node => ({
    id: String(node.id),
    name: node.name,
    value: node.version,
    symbolSize: 50,
    itemStyle: {
      color: node.hasVulnerabilities ? '#f56c6c' : '#67c23a'
    },
    label: {
      show: true,
      position: 'right',
      formatter: '{b}'
    }
  }))
  
  const links = edges.map(edge => ({
    source: String(edge.source),
    target: String(edge.target)
  }))
  
  const option = {
    tooltip: {
      formatter: (params) => {
        if (params.dataType === 'node') {
          return `<b>${params.name}</b><br/>Version: ${params.value}<br/>Vulnerabilities: ${params.data.vulnerabilityCount || 0}`
        }
        return ''
      }
    },
    series: [
      {
        type: 'graph',
        layout: 'force',
        data: graphData,
        links: links,
        roam: true,
        label: {
          position: 'right',
          formatter: '{b}'
        },
        lineStyle: {
          color: '#999',
          curveness: 0.1
        },
        emphasis: {
          focus: 'adjacency',
          lineStyle: {
            width: 4
          }
        },
        force: {
          repulsion: 200,
          edgeLength: 100
        }
      }
    ]
  }
  
  chart.setOption(option)
}

function renderTree(data) {
  if (!chartRef.value) return
  
  if (chart) {
    chart.dispose()
  }
  
  chart = echarts.init(chartRef.value)
  
  const nodes = data.nodes || []
  const edges = data.edges || []
  
  // Build tree structure
  const nodeMap = new Map()
  nodes.forEach(node => {
    nodeMap.set(String(node.id), {
      name: node.name,
      value: node.version,
      children: [],
      itemStyle: {
        color: node.hasVulnerabilities ? '#f56c6c' : '#67c23a'
      }
    })
  })
  
  edges.forEach(edge => {
    const parent = nodeMap.get(String(edge.source))
    const child = nodeMap.get(String(edge.target))
    if (parent && child) {
      parent.children.push(child)
    }
  })
  
  // Find root nodes
  const childIds = new Set(edges.map(e => String(e.target)))
  const rootNodes = nodes.filter(n => !childIds.has(String(n.id)))
  
  let treeData = []
  if (rootNodes.length > 0) {
    treeData = rootNodes.map(n => nodeMap.get(String(n.id)))
  } else if (nodes.length > 0) {
    treeData = [nodeMap.get(String(nodes[0].id))]
  }
  
  const option = {
    tooltip: {
      trigger: 'item',
      triggerOn: 'mousemove'
    },
    series: [
      {
        type: 'tree',
        data: treeData,
        top: '10%',
        left: '10%',
        bottom: '10%',
        right: '20%',
        symbolSize: 12,
        label: {
          position: 'left',
          verticalAlign: 'middle',
          align: 'right'
        },
        leaves: {
          label: {
            position: 'right',
            verticalAlign: 'middle',
            align: 'left'
          }
        },
        emphasis: {
          focus: 'descendant'
        },
        expandAndCollapse: true,
        initialTreeDepth: -1
      }
    ]
  }
  
  chart.setOption(option)
}
</script>

<style scoped>
.dependency-graph .header {
  display: flex;
  align-items: center;
  gap: 20px;
  margin-bottom: 20px;
}

.dependency-graph .header h2 {
  margin: 0;
}
</style>