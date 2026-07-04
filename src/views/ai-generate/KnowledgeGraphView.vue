<script setup>
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { getRecognitionResult } from '../../data/heritageContent'
import { useRecognitionSession } from '../../stores/recognitionSession'
import { useUserLibrary } from '../../stores/userLibrary'

const route = useRoute()
const router = useRouter()
const { currentTask } = useRecognitionSession()
const { isFavorite, toggleFavorite } = useUserLibrary()
const category = computed(
  () => currentTask.value?.resultCategory || String(route.query.category || 'porcelain'),
)
const graph = computed(() => getRecognitionResult(category.value).graph)

function collectGraph() {
  const added = toggleFavorite(graph.value, 'graph')
  ElMessage.success(added ? '知识图谱已同步至“我的收藏”' : '已取消收藏知识图谱')
}
</script>

<template>
  <main class="graph-page">
    <header>
      <button
        type="button"
        @click="router.push({ name: 'recognition-result', query: { category } })"
      >
        ‹ 返回结果
      </button>
      <div>
        <span>KNOWLEDGE GRAPH</span>
        <h1>{{ graph.title }}</h1>
        <p>{{ graph.summary }}</p>
      </div>
      <button
        :class="{ active: isFavorite('graph', graph.id) }"
        type="button"
        @click="collectGraph"
      >
        {{ isFavorite('graph', graph.id) ? '★ 已收藏' : '☆ 收藏图谱' }}
      </button>
    </header>
    <section class="graph-stage">
      <svg viewBox="0 0 1200 650" aria-hidden="true">
        <path d="M600 325 280 130M600 325 240 500M600 325 920 130M600 325 960 500" />
        <circle cx="600" cy="325" r="92" />
        <circle cx="280" cy="130" r="72" />
        <circle cx="240" cy="500" r="72" />
        <circle cx="920" cy="130" r="72" />
        <circle cx="960" cy="500" r="72" /></svg
      ><button
        v-for="(node, index) in graph.nodes"
        :key="node"
        :class="`node node-${index}`"
        type="button"
      >
        <span>{{ index === 0 ? '✿' : ['♙', '◇', '▥', '⌘'][index - 1] }}</span
        ><strong>{{ node }}</strong></button
      ><i class="pulse pulse-a"></i><i class="pulse pulse-b"></i>
    </section>
  </main>
</template>

<style scoped>
.graph-page {
  min-height: calc(100vh - 1px);
  margin-top: -78px;
  padding: 112px 5vw 45px;
  color: #ddd4c8;
  background: radial-gradient(circle at center, rgba(79, 49, 29, 0.18), transparent 36%), #050606;
}
.graph-page > header {
  max-width: 1500px;
  margin: auto;
  display: grid;
  grid-template-columns: 1fr auto 1fr;
  align-items: start;
}
.graph-page > header > button {
  width: max-content;
  height: 40px;
  color: #d0b082;
  background: transparent;
  border: 0;
  cursor: pointer;
}
.graph-page > header > button:last-child {
  justify-self: end;
  padding: 0 18px;
  border: 1px solid rgba(208, 165, 99, 0.4);
  border-radius: 6px;
}
.graph-page > header > button.active {
  color: #17120c;
  background: #d8b67d;
}
.graph-page > header > div {
  text-align: center;
}
.graph-page header span {
  color: #907752;
  font-size: 9px;
  letter-spacing: 3px;
}
.graph-page h1 {
  margin: 8px 0;
  color: #dfc192;
  font-size: 30px;
  font-weight: 500;
}
.graph-page header p {
  margin: 0;
  color: rgba(224, 217, 207, 0.45);
  font-size: 11px;
}
.graph-stage {
  position: relative;
  max-width: 1250px;
  height: 680px;
  margin: 25px auto 0;
  background-image: radial-gradient(circle, rgba(207, 165, 100, 0.1) 1px, transparent 1px);
  background-size: 28px 28px;
  border: 1px solid rgba(255, 255, 255, 0.08);
  border-radius: 12px;
  overflow: hidden;
}
.graph-stage svg {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
  fill: rgba(35, 62, 51, 0.84);
  stroke: rgba(207, 164, 98, 0.52);
  stroke-width: 1.4;
}
.graph-stage svg circle:first-of-type {
  fill: rgba(104, 50, 32, 0.9);
  stroke: #bd704d;
}
.node {
  position: absolute;
  width: 130px;
  height: 130px;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-direction: column;
  gap: 8px;
  color: #d5c19f;
  background: #15201b;
  border: 1px solid rgba(101, 143, 115, 0.45);
  border-radius: 50%;
  cursor: pointer;
  box-shadow: 0 15px 35px rgba(0, 0, 0, 0.35);
  transform: translate(-50%, -50%);
  transition: 0.25s;
}
.node span {
  color: #9fc5b4;
  font-size: 29px;
}
.node strong {
  font-size: 13px;
  font-weight: 500;
}
.node:hover {
  background: #203329;
  transform: translate(-50%, -50%) scale(1.06);
}
.node-0 {
  left: 50%;
  top: 50%;
  width: 170px;
  height: 170px;
  color: #edc18a;
  background: #4d2b20;
  border-color: #b66a49;
}
.node-0 span {
  color: #e7ab82;
}
.node-1 {
  left: 23.3%;
  top: 20%;
}
.node-2 {
  left: 20%;
  top: 77%;
}
.node-3 {
  left: 76.7%;
  top: 20%;
}
.node-4 {
  left: 80%;
  top: 77%;
}
.pulse {
  position: absolute;
  width: 7px;
  height: 7px;
  background: #e0b36e;
  border-radius: 50%;
  box-shadow: 0 0 15px #e0b36e;
  animation: travel 3.8s linear infinite;
}
.pulse-a {
  left: 50%;
  top: 50%;
}
.pulse-b {
  left: 50%;
  top: 50%;
  animation-delay: 1.9s;
}
@keyframes travel {
  0% {
    left: 50%;
    top: 50%;
  }
  50% {
    left: 23.3%;
    top: 20%;
  }
  100% {
    left: 50%;
    top: 50%;
  }
}
@media (max-width: 760px) {
  .graph-page {
    margin-top: -68px;
    padding: 88px 15px 30px;
  }
  .graph-page > header {
    grid-template-columns: 1fr auto;
  }
  .graph-page > header > div {
    grid-row: 2;
    grid-column: 1/3;
  }
  .graph-page h1 {
    font-size: 24px;
  }
  .graph-stage {
    height: 560px;
  }
  .node {
    width: 88px;
    height: 88px;
  }
  .node-0 {
    width: 120px;
    height: 120px;
  }
  .node strong {
    font-size: 10px;
  }
}
</style>
