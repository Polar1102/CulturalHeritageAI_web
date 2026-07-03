<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import tieDyeImage from '../../assets/images/tie-dye-demo.png'

const projects = [
  { name: '云水之间', time: '更新于 10:24', pos: '48% 50%' },
  { name: '蝶旋之境', time: '更新于 昨天', pos: '18% 46%' },
  { name: '靛蓝星轨', time: '更新于 5月16日', pos: '72% 42%' },
  { name: '鱼鳞幻影', time: '更新于 5月15日', pos: '36% 70%' },
  { name: '校园文创系列', time: '更新于 5月14日', pos: '82% 65%' },
]

const collaborators = [
  { name: 'IndigoDream（我）', status: '所有者', color: '#173c72' },
  { name: '蓝白之间', status: '正在编辑', color: '#2563a5' },
  { name: '染坊小筑', status: '正在查看', color: '#8b5bb5' },
  { name: '布里布气', status: '2 分钟前', color: '#d69c18' },
  { name: '自然造物', status: '离线', color: '#697386' },
]

const comments = [
  { name: '蓝白之间', time: '10:21', text: '这里的纹样过渡可以再自然一些～', color: '#2563a5' },
  { name: '染坊小筑', time: '10:18', text: '中心点的层次很棒！', color: '#8b5bb5' },
  { name: '布里布气', time: '10:15', text: '能否尝试更深的靛蓝色？', color: '#d69c18' },
]

const versions = [
  { version: 'v2.3', user: 'IndigoDream', time: '10:24', current: true },
  { version: 'v2.2', user: '蓝白之间', time: '昨天 18:32' },
  { version: 'v2.1', user: '染坊小筑', time: '昨天 16:05' },
]

const canvasRef = ref(null)
const stageRef = ref(null)
const activeTool = ref('select')
const activeRightTab = ref('layers')
const zoom = ref(100)
const brushColor = ref('#173b78')
const brushSize = ref(6)
const activeLayerId = ref(3)
const selectedProject = ref(0)
const savedLabel = ref('已保存 10:24')
const layers = ref([
  { id: 3, name: '图层 3（主纹样）', visible: true, opacity: 100, kind: 'draw', history: [], future: [], canvas: null },
  { id: 2, name: '图层 2（底色）', visible: true, opacity: 82, kind: 'draw', history: [], future: [], canvas: null },
  { id: 1, name: '背景', visible: true, opacity: 100, kind: 'image', locked: true },
])

let resizeObserver
let drawing = false
let lastPoint = null
let nextLayerId = 4

const activeLayer = computed(() => layers.value.find((layer) => layer.id === activeLayerId.value))
const baseLayer = computed(() => layers.value.find((layer) => layer.kind === 'image'))
const canvasCursor = computed(() => {
  if (activeTool.value === 'brush') return 'crosshair'
  if (activeTool.value === 'eraser') return 'cell'
  return 'default'
})

function showMessage(text, type = 'success') {
  ElMessage({ message: text, type, duration: 1800 })
}

function selectTool(tool) {
  activeTool.value = tool
  if (tool === 'text' || tool === 'shape') showMessage(`${tool === 'text' ? '文字' : '形状'}工具已准备，可在后续接入属性面板`, 'info')
}

function createLayerCanvas(width, height) {
  const canvas = document.createElement('canvas')
  canvas.width = width
  canvas.height = height
  return canvas
}

function syncCanvasSize() {
  const canvas = canvasRef.value
  const stage = stageRef.value
  if (!canvas || !stage) return
  const rect = stage.getBoundingClientRect()
  const width = Math.max(1, Math.round(rect.width))
  const height = Math.max(1, Math.round(rect.height))
  if (canvas.width === width && canvas.height === height) return

  layers.value.forEach((layer) => {
    if (layer.kind !== 'draw') return
    const oldCanvas = layer.canvas
    const resized = createLayerCanvas(width, height)
    if (oldCanvas) resized.getContext('2d').drawImage(oldCanvas, 0, 0, width, height)
    layer.canvas = resized
    layer.history = []
    layer.future = []
  })
  canvas.width = width
  canvas.height = height
  renderCanvas()
}

function renderCanvas() {
  const canvas = canvasRef.value
  if (!canvas) return
  const ctx = canvas.getContext('2d')
  ctx.clearRect(0, 0, canvas.width, canvas.height)
  ;[...layers.value].reverse().forEach((layer) => {
    if (layer.kind !== 'draw' || !layer.visible || !layer.canvas) return
    ctx.save()
    ctx.globalAlpha = layer.opacity / 100
    ctx.drawImage(layer.canvas, 0, 0)
    ctx.restore()
  })
}

function snapshotLayer(layer) {
  if (!layer?.canvas) return
  const ctx = layer.canvas.getContext('2d')
  layer.history.push(ctx.getImageData(0, 0, layer.canvas.width, layer.canvas.height))
  if (layer.history.length > 16) layer.history.shift()
  layer.future = []
}

function getPoint(event) {
  const rect = canvasRef.value.getBoundingClientRect()
  return {
    x: ((event.clientX - rect.left) / rect.width) * canvasRef.value.width,
    y: ((event.clientY - rect.top) / rect.height) * canvasRef.value.height,
  }
}

function startDrawing(event) {
  if (!['brush', 'eraser'].includes(activeTool.value)) return
  let layer = activeLayer.value
  if (!layer || layer.kind !== 'draw') {
    addLayer()
    layer = activeLayer.value
  }
  snapshotLayer(layer)
  drawing = true
  lastPoint = getPoint(event)
  canvasRef.value.setPointerCapture(event.pointerId)
}

function draw(event) {
  if (!drawing || !lastPoint) return
  const layer = activeLayer.value
  if (!layer?.canvas) return
  const point = getPoint(event)
  const ctx = layer.canvas.getContext('2d')
  ctx.save()
  ctx.lineCap = 'round'
  ctx.lineJoin = 'round'
  ctx.lineWidth = Number(brushSize.value)
  if (activeTool.value === 'eraser') {
    ctx.globalCompositeOperation = 'destination-out'
    ctx.strokeStyle = 'rgba(0,0,0,1)'
  } else {
    ctx.globalCompositeOperation = 'source-over'
    ctx.strokeStyle = brushColor.value
  }
  ctx.beginPath()
  ctx.moveTo(lastPoint.x, lastPoint.y)
  ctx.lineTo(point.x, point.y)
  ctx.stroke()
  ctx.restore()
  lastPoint = point
  renderCanvas()
  savedLabel.value = '正在保存…'
}

function stopDrawing() {
  if (!drawing) return
  drawing = false
  lastPoint = null
  window.setTimeout(() => (savedLabel.value = '已自动保存'), 450)
}

function undo() {
  const layer = activeLayer.value
  if (!layer?.canvas || !layer.history.length) return showMessage('当前图层没有可撤销的操作', 'info')
  const ctx = layer.canvas.getContext('2d')
  layer.future.push(ctx.getImageData(0, 0, layer.canvas.width, layer.canvas.height))
  ctx.putImageData(layer.history.pop(), 0, 0)
  renderCanvas()
}

function redo() {
  const layer = activeLayer.value
  if (!layer?.canvas || !layer.future.length) return showMessage('当前图层没有可重做的操作', 'info')
  const ctx = layer.canvas.getContext('2d')
  layer.history.push(ctx.getImageData(0, 0, layer.canvas.width, layer.canvas.height))
  ctx.putImageData(layer.future.pop(), 0, 0)
  renderCanvas()
}

function addLayer() {
  const display = canvasRef.value
  const id = nextLayerId++
  const layer = {
    id,
    name: `图层 ${id}（绘画）`,
    visible: true,
    opacity: 100,
    kind: 'draw',
    history: [],
    future: [],
    canvas: createLayerCanvas(display?.width || 900, display?.height || 650),
  }
  layers.value.unshift(layer)
  activeLayerId.value = id
  activeTool.value = 'brush'
  showMessage('已新建可绘画图层')
}

function deleteLayer(layer) {
  if (layer.locked) return
  const drawLayers = layers.value.filter((item) => item.kind === 'draw')
  if (drawLayers.length === 1) return showMessage('至少保留一个绘画图层', 'warning')
  layers.value = layers.value.filter((item) => item.id !== layer.id)
  activeLayerId.value = layers.value.find((item) => item.kind === 'draw')?.id
  renderCanvas()
}

function toggleLayer(layer) {
  layer.visible = !layer.visible
  renderCanvas()
}

function changeOpacity(layer, value) {
  layer.opacity = Number(value)
  renderCanvas()
}

function clearLayer() {
  const layer = activeLayer.value
  if (!layer?.canvas) return
  snapshotLayer(layer)
  layer.canvas.getContext('2d').clearRect(0, 0, layer.canvas.width, layer.canvas.height)
  renderCanvas()
  showMessage('已清空当前图层')
}

function downloadArtwork() {
  const stage = canvasRef.value
  if (!stage) return
  const exportCanvas = document.createElement('canvas')
  exportCanvas.width = stage.width
  exportCanvas.height = stage.height
  const ctx = exportCanvas.getContext('2d')
  const img = new Image()
  img.onload = () => {
    ctx.drawImage(img, 0, 0, exportCanvas.width, exportCanvas.height)
    ctx.drawImage(stage, 0, 0)
    const link = document.createElement('a')
    link.download = '云水之间-协同设计.png'
    link.href = exportCanvas.toDataURL('image/png')
    link.click()
  }
  img.src = tieDyeImage
}

onMounted(async () => {
  await nextTick()
  syncCanvasSize()
  resizeObserver = new ResizeObserver(syncCanvasSize)
  if (stageRef.value) resizeObserver.observe(stageRef.value)
})

onBeforeUnmount(() => resizeObserver?.disconnect())
</script>

<template>
  <main class="studio-page">
    <aside class="project-sidebar">
      <section class="side-section project-section">
        <div class="section-heading">
          <h2>项目</h2>
          <button type="button" @click="showMessage('新项目创建入口已打开', 'info')"><span>＋</span> 新建项目</button>
        </div>
        <label class="side-search">
          <span>⌕</span>
          <input placeholder="搜索项目" />
        </label>
        <div class="project-list">
          <button
            v-for="(project, index) in projects"
            :key="project.name"
            type="button"
            class="project-item"
            :class="{ active: selectedProject === index }"
            @click="selectedProject = index"
          >
            <span class="project-thumb" :style="{ backgroundImage: `url(${tieDyeImage})`, backgroundPosition: project.pos }"></span>
            <span class="project-copy"><strong>{{ project.name }}</strong><small>{{ project.time }}</small></span>
            <span class="more">•••</span>
          </button>
        </div>
        <button class="text-link" type="button">查看全部项目（12）</button>
      </section>

      <section class="side-section collaborator-section">
        <div class="section-heading">
          <h2>协作者 <span>5</span></h2>
          <button class="outline-mini" type="button" @click="showMessage('邀请链接已复制')">邀请成员</button>
        </div>
        <div class="collaborator" v-for="(person, index) in collaborators" :key="person.name">
          <span class="avatar" :style="{ background: person.color }">{{ person.name.slice(0, 1) }}</span>
          <span class="person-name">{{ person.name }}</span>
          <span v-if="index === 0" class="owner-badge">所有者</span>
          <small v-else :class="{ online: index < 3 }">{{ person.status }}</small>
        </div>
      </section>

      <section class="side-section activity-section">
        <h2>项目动态</h2>
        <div class="activity"><span class="dot violet"></span><p><b>染坊小筑</b> 添加了批注</p><time>10:21</time></div>
        <div class="activity"><span class="dot blue"></span><p><b>蓝白之间</b> 修改了图层 3</p><time>10:18</time></div>
        <div class="activity"><span class="dot gold"></span><p><b>你</b> 保存了新版本 v2.3</p><time>10:15</time></div>
        <button class="text-link" type="button">查看全部动态</button>
      </section>
    </aside>

    <section class="workspace">
      <header class="workspace-header">
        <div class="document-title">
          <button type="button">云水之间⌄</button>
          <span>◷</span>
          <small>{{ savedLabel }}</small>
        </div>
        <div class="toolbar">
          <div class="tool-group primary-tools">
            <button :class="{ active: activeTool === 'select' }" type="button" @click="selectTool('select')"><span>➤</span>选择</button>
            <button :class="{ active: activeTool === 'brush' }" type="button" @click="selectTool('brush')"><span>✎</span>画笔</button>
            <button :class="{ active: activeTool === 'eraser' }" type="button" @click="selectTool('eraser')"><span>◇</span>橡皮</button>
            <button :class="{ active: activeTool === 'shape' }" type="button" @click="selectTool('shape')"><span>□</span>形状</button>
            <button :class="{ active: activeTool === 'text' }" type="button" @click="selectTool('text')"><span>T</span>文字</button>
          </div>
          <div v-if="activeTool === 'brush' || activeTool === 'eraser'" class="brush-options">
            <input v-if="activeTool === 'brush'" v-model="brushColor" type="color" aria-label="画笔颜色" />
            <input v-model="brushSize" type="range" min="2" max="36" aria-label="画笔粗细" />
            <b>{{ brushSize }}px</b>
          </div>
          <div class="tool-group action-tools">
            <button type="button" title="撤销" @click="undo">↶</button>
            <button type="button" title="重做" @click="redo">↷</button>
            <button class="zoom-select" type="button" @click="zoom = zoom === 100 ? 85 : 100">{{ zoom }}%⌄</button>
            <button type="button" @click="showMessage('设计已保存')">▣ 保存</button>
            <button type="button" @click="showMessage('已复制协作邀请链接')">♙ 邀请</button>
            <button class="share-button" type="button" @click="downloadArtwork">导出</button>
          </div>
        </div>
      </header>

      <div class="canvas-shell">
        <div class="ruler ruler-x"><span v-for="n in 7" :key="n">{{ (n - 1) * 200 }}</span></div>
        <div class="ruler ruler-y"><span v-for="n in 6" :key="n">{{ (n - 1) * 200 }}</span></div>
        <div class="floating-tools">
          <button :class="{ active: activeTool === 'select' }" type="button" title="选择" @click="selectTool('select')">➤</button>
          <button :class="{ active: activeTool === 'brush' }" type="button" title="画笔" @click="selectTool('brush')">✎</button>
          <button :class="{ active: activeTool === 'eraser' }" type="button" title="橡皮" @click="selectTool('eraser')">◇</button>
          <button type="button" title="清空当前图层" @click="clearLayer">⌫</button>
          <span class="tool-divider"></span>
          <button type="button" title="新建图层" @click="addLayer">＋</button>
          <button type="button" title="更多">•••</button>
        </div>

        <div class="artboard-wrap" :style="{ transform: `scale(${zoom / 100})` }">
          <div ref="stageRef" class="artboard" data-testid="drawing-stage">
            <img
              :src="tieDyeImage"
              alt="蓝白放射状扎染作品“云水之间”"
              :style="{ opacity: baseLayer?.visible ? baseLayer.opacity / 100 : 0 }"
            />
            <canvas
              ref="canvasRef"
              :style="{ cursor: canvasCursor, pointerEvents: ['brush', 'eraser'].includes(activeTool) ? 'auto' : 'none' }"
              @pointerdown.prevent="startDrawing"
              @pointermove.prevent="draw"
              @pointerup="stopDrawing"
              @pointercancel="stopDrawing"
              @pointerleave="stopDrawing"
            ></canvas>
            <div class="cursor-tag cursor-violet"><i></i><span>染坊小筑</span></div>
            <div class="cursor-tag cursor-gold"><i></i><span>布里布气</span></div>
            <div class="comment-pin"><span class="mini-avatar">蓝</span><p><b>蓝白之间</b><small>10:21</small><br />这里的纹样过渡可以<br />再自然一些～</p></div>
          </div>
        </div>
      </div>

      <footer class="canvas-footer">
        <button class="active" type="button">画布 1</button>
        <button type="button">画布 2</button>
        <button type="button" @click="showMessage('已添加新画布')">＋</button>
        <span></span>
        <button type="button">⛶</button>
        <input v-model="zoom" type="range" min="70" max="120" />
        <b>{{ zoom }}%</b>
        <button type="button">?</button>
      </footer>
    </section>

    <aside class="inspector-sidebar">
      <section class="inspector-card layer-card">
        <div class="inspector-tabs">
          <button :class="{ active: activeRightTab === 'layers' }" type="button" @click="activeRightTab = 'layers'">图层</button>
          <button :class="{ active: activeRightTab === 'comments' }" type="button" @click="activeRightTab = 'comments'">批注 (3)</button>
          <button :class="{ active: activeRightTab === 'versions' }" type="button" @click="activeRightTab = 'versions'">版本</button>
        </div>

        <template v-if="activeRightTab === 'layers'">
          <div class="layer-settings">
            <select aria-label="图层混合模式"><option>正常</option><option>正片叠底</option><option>柔光</option></select>
            <label>不透明度 <b>{{ activeLayer?.opacity || 100 }}%</b></label>
          </div>
          <div class="layer-row" v-for="layer in layers" :key="layer.id" :class="{ active: activeLayerId === layer.id }" @click="activeLayerId = layer.id">
            <button type="button" :aria-label="layer.visible ? '隐藏图层' : '显示图层'" @click.stop="toggleLayer(layer)">{{ layer.visible ? '◉' : '○' }}</button>
            <span class="layer-thumb" :class="{ image: layer.kind === 'image' }" :style="layer.kind === 'image' ? { backgroundImage: `url(${tieDyeImage})` } : {}"></span>
            <span class="layer-name">{{ layer.name }}</span>
            <button v-if="layer.locked" type="button" title="锁定">▣</button>
            <button v-else type="button" title="删除图层" @click.stop="deleteLayer(layer)">×</button>
            <input v-if="activeLayerId === layer.id && layer.kind === 'draw'" :value="layer.opacity" type="range" min="0" max="100" @input="changeOpacity(layer, $event.target.value)" />
          </div>
          <button class="add-layer-button" type="button" @click="addLayer">＋ 新建绘画图层</button>
        </template>

        <div v-else-if="activeRightTab === 'comments'" class="compact-panel">
          <article v-for="comment in comments" :key="comment.time">
            <span class="avatar" :style="{ background: comment.color }">{{ comment.name[0] }}</span>
            <p><b>{{ comment.name }}</b><small>{{ comment.time }}</small><br />{{ comment.text }}</p>
          </article>
        </div>

        <div v-else class="compact-panel version-compact">
          <article v-for="version in versions" :key="version.version">
            <i></i><p><b>{{ version.version }}</b><small>{{ version.current ? '当前版本' : version.time }}</small><br />{{ version.user }}</p>
          </article>
        </div>
      </section>

      <section class="inspector-card comments-card">
        <div class="card-heading"><h3>批注</h3><button type="button">全部已读</button></div>
        <article v-for="comment in comments" :key="comment.name">
          <span class="avatar" :style="{ background: comment.color }">{{ comment.name[0] }}</span>
          <div><p><b>{{ comment.name }}</b><time>{{ comment.time }}</time></p><span>{{ comment.text }}</span><button type="button">回复</button></div>
          <button type="button">•••</button>
        </article>
      </section>

      <section class="inspector-card version-card">
        <div class="card-heading"><h3>版本记录</h3><button type="button">查看全部</button></div>
        <div class="version" v-for="version in versions" :key="version.version" :class="{ current: version.current }">
          <i></i><div><b>{{ version.version }}</b><p>{{ version.user }} <span>{{ version.time }}</span></p></div><small v-if="version.current">当前版本</small>
        </div>
      </section>
    </aside>
  </main>
</template>

<style scoped>
.studio-page { --ink:#102653; --blue:#123a78; height: calc(100vh - 86px); min-height: 620px; display: grid; grid-template-columns: 260px minmax(620px, 1fr) 292px; gap: 12px; padding: 12px 18px 14px; overflow: hidden; color: #172849; background: #f5f7fb; }
button, input, select { font: inherit; }
button { color: inherit; }
.project-sidebar, .inspector-sidebar { min-height: 0; overflow-y: auto; scrollbar-width: thin; scrollbar-color: #dbe3f0 transparent; }
.project-sidebar { display: flex; flex-direction: column; gap: 12px; }
.side-section, .inspector-card, .workspace-header, .canvas-footer { background: #fff; border: 1px solid #edf0f5; border-radius: 11px; box-shadow: 0 5px 18px rgba(27, 50, 84, .045); }
.side-section { padding: 16px 14px; }
.section-heading, .card-heading { display: flex; align-items: center; justify-content: space-between; }
h2, h3 { margin: 0; font-size: 14px; color: #12284d; }
.section-heading > button, .card-heading button { padding: 0; border: 0; background: none; font-size: 12px; cursor: pointer; }
.side-search { height: 32px; margin-top: 14px; display: flex; align-items: center; gap: 7px; padding: 0 10px; border: 1px solid #dce3ee; border-radius: 6px; background: #f8faff; color: #8694aa; }
.side-search input { min-width: 0; flex: 1; border: 0; outline: 0; background: transparent; font-size: 12px; }
.project-list { margin-top: 10px; display: grid; gap: 5px; }
.project-item { width: 100%; min-height: 52px; display: flex; align-items: center; gap: 9px; padding: 6px; border: 0; border-radius: 7px; background: transparent; text-align: left; cursor: pointer; transition: .2s ease; }
.project-item:hover { background: #f1f5fb; transform: translateX(2px); }
.project-item.active { color: #fff; background: linear-gradient(135deg, #173d7a, #0d2255); box-shadow: 0 5px 13px rgba(16, 46, 98, .22); }
.project-thumb { width: 42px; height: 42px; flex: none; border-radius: 6px; background-size: 170px auto; }
.project-copy { min-width: 0; flex: 1; display: flex; flex-direction: column; gap: 5px; }
.project-copy strong { overflow: hidden; font-size: 12px; white-space: nowrap; text-overflow: ellipsis; }
.project-copy small { opacity: .7; font-size: 10px; }
.more { letter-spacing: -1px; }
.text-link { display: block; margin: 12px auto 0; padding: 0; border: 0; background: none; color: #173b72; font-size: 11px; cursor: pointer; }
.collaborator-section { padding-bottom: 12px; }
.outline-mini { padding: 5px 8px !important; border: 1px solid #d9e1ed !important; border-radius: 5px !important; }
.collaborator { display: flex; align-items: center; min-height: 35px; gap: 8px; font-size: 11px; }
.collaborator:first-of-type { margin-top: 9px; }
.avatar, .mini-avatar { display: grid; place-items: center; flex: none; color: #fff; border-radius: 50%; font-size: 10px; box-shadow: inset 0 0 0 2px rgba(255,255,255,.35); }
.avatar { width: 24px; height: 24px; }
.person-name { flex: 1; white-space: nowrap; }
.collaborator small { color: #929db0; font-size: 9px; }
.collaborator small.online::before { content:''; width: 5px; height: 5px; display: inline-block; margin-right: 5px; border-radius: 50%; background: #3fc98b; }
.owner-badge { padding: 3px 5px; border-radius: 4px; color: #245ba6; background: #e9f1ff; font-size: 9px; }
.activity-section { flex: 1; min-height: 175px; }
.activity-section h2 { margin-bottom: 11px; }
.activity { min-height: 34px; display: flex; align-items: center; gap: 7px; font-size: 10px; }
.activity .dot { width: 18px; height: 18px; flex: none; border-radius: 50%; opacity: .85; }
.dot.violet { background:#c9b1e9 }.dot.blue{background:#9ec8eb}.dot.gold{background:#eed49b}
.activity p { flex:1; margin:0; color:#5f6f86 }.activity b{color:#263c5e}.activity time{color:#9ba5b4}
.workspace { min-width: 0; min-height: 0; display: grid; grid-template-rows: auto 1fr 46px; }
.workspace-header { position: relative; z-index: 3; padding: 10px 12px 8px; border-radius: 10px 10px 0 0; }
.document-title { height: 27px; display: flex; align-items: center; gap: 13px; padding: 0 2px 9px; border-bottom: 1px solid #eef1f5; }
.document-title button { padding:0; border:0; background:none; font-weight:700; cursor:pointer }.document-title span,.document-title small{color:#8794aa;font-size:11px}
.toolbar { min-height: 41px; display: flex; align-items: center; gap: 12px; padding-top: 8px; }
.tool-group { display: flex; align-items: center; gap: 3px; }
.toolbar button { height: 31px; padding: 0 9px; display: flex; align-items: center; gap: 5px; border: 0; border-radius: 6px; background: transparent; font-size: 11px; cursor: pointer; white-space: nowrap; }
.toolbar button:hover, .toolbar button.active { color: #174590; background: #eaf1ff; }
.toolbar button span { font-size: 15px; }
.primary-tools { padding-right: 8px; border-right: 1px solid #e1e6ee; }
.brush-options { height: 31px; display: flex; align-items: center; gap: 6px; padding: 0 8px; border-radius: 6px; background:#f4f7fb; }
.brush-options input[type='color'] { width: 20px; height: 20px; padding: 0; border: 0; border-radius: 50%; overflow:hidden }.brush-options input[type='range']{width:58px}.brush-options b{font-size:9px;color:#6f7e93}
.action-tools { margin-left: auto; }.toolbar .share-button{color:#fff;background:#102d66}.toolbar .share-button:hover{color:#fff;background:#1d56a0}
.canvas-shell { position: relative; min-height: 0; overflow: hidden; background: linear-gradient(#eef2f7 1px, transparent 1px), linear-gradient(90deg,#eef2f7 1px,transparent 1px), #f8f9fb; background-size: 28px 28px; }
.ruler { position:absolute; z-index:2; display:flex; color:#8895aa; background:#f8fafc; font-size:9px; }
.ruler-x { inset:0 0 auto 18px; height:20px; justify-content:space-around; align-items:center; border-bottom:1px solid #dfe5ed; background-image:repeating-linear-gradient(90deg,transparent 0 9px,#cfd7e3 10px 11px) }
.ruler-y { inset:20px auto 0 0; width:18px; flex-direction:column; justify-content:space-around; align-items:center; border-right:1px solid #dfe5ed; background-image:repeating-linear-gradient(0deg,transparent 0 9px,#cfd7e3 10px 11px) }.ruler-y span{transform:rotate(-90deg)}
.artboard-wrap { position:absolute; inset:20px 20px 0 20px; display:grid; place-items:center; transform-origin:center; transition:transform .2s ease; }
.artboard { position:relative; width:min(94%, 920px); aspect-ratio: 1.28 / 1; overflow:hidden; background:#d9e4ef; box-shadow:0 12px 38px rgba(18,43,81,.16); user-select:none; }
.artboard img, .artboard canvas { position:absolute; inset:0; width:100%; height:100%; }
.artboard img { object-fit:cover; transition:opacity .2s ease; }
.artboard canvas { z-index:2; touch-action:none; }
.floating-tools { position:absolute; z-index:5; left:30px; top:54px; width:38px; padding:7px 5px; display:grid; gap:4px; border-radius:9px; background:rgba(255,255,255,.96); box-shadow:0 7px 20px rgba(23,44,77,.14); }
.floating-tools button { width:28px;height:28px;border:0;border-radius:5px;background:transparent;cursor:pointer }.floating-tools button:hover,.floating-tools button.active{color:#174891;background:#eaf1ff}.tool-divider{height:1px;background:#e7ebf1}
.cursor-tag { position:absolute; z-index:3; display:flex; align-items:center; filter:drop-shadow(0 3px 4px rgba(0,0,0,.12)); pointer-events:none }.cursor-tag i{width:0;height:0;border-top:9px solid transparent;border-bottom:9px solid transparent;border-left:15px solid currentColor;transform:rotate(-20deg)}.cursor-tag span{margin:16px 0 0 -2px;padding:4px 8px;border-radius:5px;color:#fff;font-size:9px}.cursor-violet{left:18%;top:53%;color:#7f4cc2}.cursor-violet span{background:#7f4cc2}.cursor-gold{left:68%;top:66%;color:#e0a512}.cursor-gold span{background:#e0a512}
.comment-pin { position:absolute; z-index:3; left:71%; top:13%; width:155px; display:flex; gap:7px; padding:12px; border-radius:10px; background:rgba(255,255,255,.96); box-shadow:0 8px 20px rgba(7,31,72,.16); pointer-events:none }.comment-pin:after{content:'';position:absolute;left:18px;bottom:-8px;border:8px solid transparent;border-top-color:#fff}.mini-avatar{width:20px;height:20px;background:#2462a0}.comment-pin p{margin:0;color:#243553;font-size:10px;line-height:1.7}.comment-pin small{margin-left:5px;color:#96a0af;font-weight:400}
.canvas-footer { z-index:4; height:46px; display:flex; align-items:center; padding:0 10px; border-radius:0 0 10px 10px; }.canvas-footer button{height:100%;padding:0 11px;border:0;background:none;cursor:pointer}.canvas-footer button.active{border-bottom:2px solid #173d82;font-weight:700}.canvas-footer span{flex:1}.canvas-footer input{width:130px}.canvas-footer b{width:48px;text-align:center;font-size:11px}
.inspector-sidebar { display:flex; flex-direction:column; gap:12px; }.inspector-card{padding:13px}.inspector-tabs{height:36px;display:flex;align-items:flex-start;border-bottom:1px solid #e7ebf1}.inspector-tabs button{position:relative;flex:1;padding:0 0 12px;border:0;background:none;font-size:12px;cursor:pointer}.inspector-tabs button.active{color:#183c7a;font-weight:700}.inspector-tabs button.active:after{content:'';position:absolute;left:22%;right:22%;bottom:-1px;height:2px;background:#173f8a}
.layer-settings{height:56px;display:flex;align-items:center;gap:10px}.layer-settings select{width:115px;height:30px;padding:0 7px;border:1px solid #dce3ed;border-radius:5px;background:#fff;color:#4b5d77;font-size:10px}.layer-settings label{font-size:9px;color:#8390a4}.layer-settings b{margin-left:4px;color:#53637a}
.layer-row{position:relative;min-height:44px;display:flex;align-items:center;gap:7px;padding:5px;border-radius:6px;cursor:pointer}.layer-row.active{background:#edf3ff;color:#174896}.layer-row>button{width:20px;padding:0;border:0;background:none;cursor:pointer}.layer-thumb{width:31px;height:31px;border:1px solid #dbe1e9;border-radius:4px;background:linear-gradient(45deg,#f1f3f6 25%,transparent 25%),linear-gradient(-45deg,#f1f3f6 25%,transparent 25%),linear-gradient(45deg,transparent 75%,#f1f3f6 75%),linear-gradient(-45deg,transparent 75%,#f1f3f6 75%);background-size:10px 10px;background-position:0 0,0 5px,5px -5px,-5px 0}.layer-thumb.image{background-size:cover;background-position:center}.layer-name{min-width:0;flex:1;overflow:hidden;white-space:nowrap;text-overflow:ellipsis;font-size:10px}.layer-row input{position:absolute;left:65px;right:28px;bottom:0;width:calc(100% - 100px);height:3px}.add-layer-button{width:100%;height:30px;margin-top:9px;border:1px dashed #b9c6da;border-radius:6px;background:#f9fbff;color:#315c9b;font-size:10px;cursor:pointer}
.compact-panel article{display:flex;gap:8px;padding:10px 2px;border-bottom:1px solid #eef1f5}.compact-panel p{margin:0;font-size:10px;line-height:1.6}.compact-panel small{margin-left:6px;color:#96a0b0}.version-compact i{width:8px;height:8px;margin-top:6px;border:2px solid #2859a2;border-radius:50%}
.card-heading{margin-bottom:8px}.card-heading button{color:#3670ba}.comments-card article{display:flex;gap:8px;padding:8px 0}.comments-card article>div{min-width:0;flex:1}.comments-card article>button{border:0;background:none;font-size:9px}.comments-card p{margin:0 0 3px;font-size:10px}.comments-card time{margin-left:6px;color:#99a3b1;font-weight:400}.comments-card article div>span{display:block;color:#637189;font-size:9px;white-space:nowrap;overflow:hidden;text-overflow:ellipsis}.comments-card article div>button{padding:4px 0;border:0;background:none;color:#2b65ae;font-size:9px;cursor:pointer}
.version-card{flex:1;min-height:185px}.version{position:relative;min-height:58px;display:flex;gap:10px;padding:10px 8px 8px 18px;border-left:1px solid #d9e1ec;font-size:10px}.version.current{border-radius:6px;background:#f2f6fc}.version i{position:absolute;left:-5px;top:15px;width:9px;height:9px;border:2px solid #bfc9d8;border-radius:50%;background:#fff}.version.current i{border-color:#1e56a2}.version div{flex:1}.version p{margin:6px 0 0;color:#7e8a9e}.version p span{margin-left:8px}.version>small{align-self:center;padding:4px;color:#2b63a9;background:#fff;border-radius:4px}
@media (max-width: 1320px) { .studio-page{grid-template-columns:220px minmax(560px,1fr) 250px;padding-inline:10px}.primary-tools button{padding-inline:6px}.toolbar{gap:5px}.action-tools button:nth-child(5){display:none}.comment-pin{left:67%} }
@media (max-width: 1050px) { .studio-page{grid-template-columns:1fr 250px}.project-sidebar{display:none}.studio-page{min-height:650px}.artboard{width:92%} }
@media (max-width: 780px) { .studio-page{height:auto;min-height:calc(100vh - 72px);grid-template-columns:1fr;padding:8px;overflow:auto}.workspace{height:720px}.inspector-sidebar{display:grid;grid-template-columns:1fr}.comments-card,.version-card{display:none}.primary-tools button{font-size:0}.primary-tools button span{font-size:15px}.action-tools button:nth-child(-n+2){display:none}.comment-pin{display:none} }
</style>
