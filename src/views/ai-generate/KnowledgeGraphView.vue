<script setup>
import { computed, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { getRecognitionResult } from '../../data/heritageContent'
import { useRecognitionSession } from '../../stores/recognitionSession'
import { useUserLibrary } from '../../stores/userLibrary'
import ForceKnowledgeGraph from '../../components/knowledge/ForceKnowledgeGraph.vue'

const route = useRoute()
const router = useRouter()
const { currentTask } = useRecognitionSession()
const { isFavorite, toggleFavorite } = useUserLibrary()
const category = computed(
  () => currentTask.value?.resultCategory || String(route.query.category || 'porcelain'),
)
const graph = computed(() => getRecognitionResult(category.value).graph)
const selectedNode = ref(null)

function collectGraph() {
  const added = toggleFavorite(graph.value, 'graph')
  ElMessage.success(added ? '知识图谱已同步至“我的收藏”' : '已取消收藏知识图谱')
}

function selectNode(node) {
  selectedNode.value = node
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
      <ForceKnowledgeGraph :graph="graph" @select="selectNode" />
    </section>
    <aside class="graph-detail" aria-live="polite">
      <template v-if="selectedNode">
        <span>当前节点</span><strong>{{ selectedNode.name }}</strong>
        <p>{{ selectedNode.description || '该节点与中心主题存在知识关联，可拖拽节点继续探索。' }}</p>
      </template>
      <p v-else>拖拽、缩放图谱，或选择下方节点查看关联信息。</p>
    </aside>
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
.graph-detail { max-width: 1250px; min-height: 58px; margin: 12px auto 0; padding: 11px 16px; display: flex; align-items: center; gap: 12px; color: rgba(225,217,206,.52); background: rgba(16,17,17,.78); border: 1px solid rgba(255,255,255,.07); border-radius: 8px; font-size: 12px; }
.graph-detail span { color: #9b8058; font-size: 9px; letter-spacing: 1.5px; }
.graph-detail strong { color: #dfbd86; font-size: 14px; }
.graph-detail p { margin: 0; }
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
  .graph-detail { align-items: flex-start; flex-direction: column; }
}
</style>
