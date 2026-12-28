<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { use } from 'echarts/core'
import { GraphChart } from 'echarts/charts'
import { TooltipComponent } from 'echarts/components'
import { CanvasRenderer } from 'echarts/renderers'
import * as echarts from 'echarts/core'

use([GraphChart, TooltipComponent, CanvasRenderer])

const props = defineProps({
  graph: { type: Object, required: true },
})
const emit = defineEmits(['select'])
const chartRoot = ref(null)
const activeNodeId = ref('')
let chart
let resizeObserver
const prefersReducedMotion = window.matchMedia('(prefers-reduced-motion: reduce)').matches

const nodes = computed(() =>
  (props.graph?.nodes || []).map((node, index) => {
    const normalized = typeof node === 'string' ? { id: node, name: node } : node
    return {
      ...normalized,
      id: String(normalized.id || normalized.name || index),
      name: normalized.name || normalized.label || String(normalized.id || index),
      symbolSize: normalized.symbolSize || (index === 0 ? 96 : 66),
      itemStyle: {
        color: index === 0 ? '#723f2c' : index % 2 ? '#234338' : '#4b3828',
        borderColor: index === 0 ? '#d2825b' : '#caa261',
        borderWidth: 1.5,
        ...normalized.itemStyle,
      },
    }
  }),
)

const links = computed(() => {
  if (Array.isArray(props.graph?.links)) return props.graph.links
  const center = nodes.value[0]?.id
  return nodes.value.slice(1).map((node) => ({ source: center, target: node.id, name: '关联' }))
})

function buildOption() {
  return {
    animation: !prefersReducedMotion,
    animationDurationUpdate: prefersReducedMotion ? 0 : 420,
    tooltip: {
      trigger: 'item',
      renderMode: 'richText',
      backgroundColor: 'rgba(12,13,13,.96)',
      borderColor: 'rgba(211,169,103,.55)',
      textStyle: { color: '#e1d5c4' },
      formatter(params) {
        if (params.dataType === 'edge') return params.data.name || '关联关系'
        return `${params.data.name}${params.data.description ? `\n${params.data.description}` : ''}`
      },
    },
    aria: {
      enabled: true,
      description: `${props.graph.title || '知识图谱'}，包含 ${nodes.value.length} 个节点。`,
    },
    series: [
      {
        type: 'graph',
        layout: 'force',
        roam: true,
        draggable: true,
        data: nodes.value,
        links: links.value,
        edgeSymbol: ['none', 'arrow'],
        edgeSymbolSize: 7,
        force: { repulsion: 520, edgeLength: [145, 215], gravity: 0.08, friction: 0.6 },
        label: { show: true, color: '#eadcc6', fontSize: 13, fontFamily: 'Microsoft YaHei' },
        edgeLabel: {
          show: true,
          color: 'rgba(220,197,161,.58)',
          fontSize: 10,
          formatter: (params) => params.data.name || '',
        },
        lineStyle: { color: '#b68d55', width: 1.3, opacity: 0.62, curveness: 0.08 },
        emphasis: {
          focus: 'adjacency',
          scale: 1.12,
          lineStyle: { width: 2.4, opacity: 1 },
        },
      },
    ],
  }
}

function selectNode(node) {
  activeNodeId.value = node.id
  const dataIndex = nodes.value.findIndex((item) => item.id === node.id)
  if (dataIndex >= 0) {
    chart?.dispatchAction({ type: 'downplay', seriesIndex: 0 })
    chart?.dispatchAction({ type: 'highlight', seriesIndex: 0, dataIndex })
    chart?.dispatchAction({ type: 'showTip', seriesIndex: 0, dataIndex })
  }
  emit('select', node)
}

function renderChart() {
  if (!chartRoot.value) return
  if (!chart) {
    chart = echarts.init(chartRoot.value, null, { renderer: 'canvas' })
    chart.on('click', (params) => {
      if (params.dataType === 'node') selectNode(params.data)
    })
  }
  chart.setOption(buildOption(), true)
}

onMounted(() => {
  renderChart()
  resizeObserver = new ResizeObserver(() => chart?.resize())
  resizeObserver.observe(chartRoot.value)
})

watch(
  () => props.graph,
  async () => {
    activeNodeId.value = ''
    await nextTick()
    renderChart()
  },
  { deep: true },
)

onBeforeUnmount(() => {
  resizeObserver?.disconnect()
  chart?.dispose()
})
</script>

<template>
  <section class="force-graph" :aria-label="graph.title">
    <div ref="chartRoot" class="force-graph__canvas"></div>
    <nav class="force-graph__nodes" aria-label="知识图谱节点列表">
      <button
        v-for="node in nodes"
        :key="node.id"
        type="button"
        :class="{ active: activeNodeId === node.id }"
        @click="selectNode(node)"
      >
        {{ node.name }}
      </button>
    </nav>
  </section>
</template>

<style scoped>
.force-graph{position:relative;height:100%;min-height:540px}.force-graph__canvas{position:absolute;inset:0}.force-graph__nodes{position:absolute;right:18px;bottom:18px;left:18px;display:flex;justify-content:center;flex-wrap:wrap;gap:8px;pointer-events:none}.force-graph__nodes button{height:34px;padding:0 12px;color:#cdbb9f;background:rgba(8,9,9,.84);border:1px solid rgba(211,169,103,.26);border-radius:18px;cursor:pointer;pointer-events:auto}.force-graph__nodes button:hover,.force-graph__nodes button:focus-visible,.force-graph__nodes button.active{color:#17120c;background:#d7b47b;border-color:#e2c28f}.force-graph__nodes button:focus-visible{outline:3px solid rgba(229,194,139,.35);outline-offset:2px}
@media(max-width:760px){.force-graph{min-height:470px}.force-graph__nodes{right:8px;bottom:8px;left:8px;gap:5px}.force-graph__nodes button{height:30px;padding:0 9px;font-size:11px}}
</style>
