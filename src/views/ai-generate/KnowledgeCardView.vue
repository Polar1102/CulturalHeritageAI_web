<script setup>
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import {
  getRecognitionKnowledgeCard,
  getRecognitionResult,
  resolveHeritageImage,
} from '../../data/heritageContent'
import { useRecognitionSession } from '../../stores/recognitionSession'
import { useUserLibrary } from '../../stores/userLibrary'

const route = useRoute()
const router = useRouter()
const { currentTask } = useRecognitionSession()
const { isFavorite, toggleFavorite } = useUserLibrary()
const category = computed(
  () => currentTask.value?.resultCategory || String(route.query.category || 'porcelain'),
)
const card = computed(() => getRecognitionKnowledgeCard(category.value))
const result = computed(() => getRecognitionResult(category.value))
const image = computed(
  () => currentTask.value?.imageData || resolveHeritageImage(result.value.imageKey),
)

function collectCard() {
  const added = toggleFavorite(card.value, 'knowledge')
  ElMessage.success(added ? '知识卡片已同步至“我的收藏”' : '已取消收藏知识卡片')
}
</script>

<template>
  <main class="card-page">
    <header class="card-nav">
      <button
        type="button"
        @click="router.push({ name: 'recognition-result', query: { category } })"
      >
        ‹ 返回结果
      </button>
      <div><span>⬡</span><strong>智能识读</strong></div>
      <button type="button" @click="router.push('/ai-generate')">重新识读</button>
    </header>
    <section class="card-layout">
      <div class="artifact-column">
        <div class="artifact-haze"></div>
        <img :src="image" :style="{ objectPosition: result.position }" :alt="card.title" />
      </div>
      <div class="knowledge-column">
        <div class="title-row">
          <div>
            <h1>{{ card.title }}</h1>
            <div class="tag-row">
              <span v-for="tag in card.tags" :key="tag">{{ tag }}</span>
            </div>
          </div>
          <button
            :class="{ active: isFavorite('knowledge', card.id) }"
            type="button"
            @click="collectCard"
          >
            {{ isFavorite('knowledge', card.id) ? '★ 已收藏' : '☆ 收藏卡片' }}
          </button>
        </div>
        <div class="module-grid">
          <article class="info-module">
            <header>
              <span>♙</span>
              <h2>基本信息</h2>
            </header>
            <ul>
              <li v-for="item in card.basic" :key="item">{{ item }}</li>
            </ul>
          </article>
          <article>
            <header>
              <span>♨</span>
              <h2>工艺技法</h2>
            </header>
            <p>{{ card.technique }}</p>
          </article>
          <article>
            <header>
              <span>❀</span>
              <h2>文化寓意</h2>
            </header>
            <p>{{ card.culture }}</p>
          </article>
        </div>
        <button
          class="graph-entry"
          type="button"
          @click="router.push({ name: 'recognition-graph', query: { category } })"
        >
          <span>⌘</span>
          <div>
            <strong>查看知识图谱</strong><small>探索该文物的年代、工艺、纹样与文化关系</small>
          </div>
          <b>›</b>
        </button>
      </div>
    </section>
  </main>
</template>

<style scoped>
.card-page {
  min-height: 100vh;
  margin-top: -78px;
  color: #ddd4c8;
  background: radial-gradient(circle at 29% 44%, rgba(105, 72, 36, 0.12), transparent 30%), #050606;
}
.card-nav {
  height: 78px;
  padding: 0 45px;
  display: grid;
  grid-template-columns: 1fr auto 1fr;
  align-items: center;
  background: rgba(2, 3, 3, 0.86);
  border-bottom: 1px solid rgba(255, 255, 255, 0.05);
}
.card-nav button {
  width: max-content;
  color: #d1c0a5;
  background: transparent;
  border: 0;
  cursor: pointer;
}
.card-nav button:last-child {
  justify-self: end;
  height: 40px;
  padding: 0 20px;
  color: #d6b277;
  border: 1px solid rgba(206, 164, 100, 0.4);
  border-radius: 6px;
}
.card-nav > div {
  display: flex;
  align-items: center;
  gap: 12px;
  color: #d8ad6d;
}
.card-nav > div span {
  font-size: 27px;
}
.card-nav > div strong {
  font-size: 15px;
  font-weight: 500;
}
.card-layout {
  width: min(calc(100% - 80px), 1580px);
  min-height: 820px;
  margin: auto;
  display: grid;
  grid-template-columns: minmax(500px, 0.9fr) minmax(650px, 1.1fr);
  gap: 55px;
  align-items: center;
}
.artifact-column {
  position: relative;
  height: 760px;
  display: grid;
  place-items: center;
}
.artifact-column img {
  position: relative;
  z-index: 1;
  width: 100%;
  height: 100%;
  object-fit: contain;
  filter: brightness(0.82) saturate(0.86) drop-shadow(0 28px 38px rgba(0, 0, 0, 0.6));
}
.artifact-haze {
  position: absolute;
  inset: 12%;
  background: radial-gradient(ellipse at center, rgba(105, 80, 48, 0.26), transparent 68%);
  filter: blur(20px);
}
.knowledge-column {
  padding: 30px 0;
}
.title-row {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 20px;
}
.title-row h1 {
  margin: 0;
  color: #dfc8a3;
  font-family: 'STSong', 'SimSun', serif;
  font-size: 43px;
  font-weight: 400;
  letter-spacing: 0.09em;
}
.title-row > button {
  height: 42px;
  padding: 0 18px;
  color: #d5ad6e;
  background: transparent;
  border: 1px solid rgba(205, 162, 98, 0.38);
  border-radius: 6px;
  cursor: pointer;
}
.title-row > button:hover,
.title-row > button.active {
  color: #17120c;
  background: #d7b57c;
}
.tag-row {
  margin-top: 15px;
  display: flex;
  gap: 10px;
}
.tag-row span {
  padding: 7px 15px;
  color: #8fb7aa;
  background: rgba(44, 91, 77, 0.22);
  border: 1px solid rgba(68, 123, 105, 0.18);
  border-radius: 5px;
  font-size: 12px;
}
.module-grid {
  margin-top: 28px;
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 15px;
}
.module-grid article {
  min-height: 190px;
  padding: 22px;
  background: linear-gradient(145deg, rgba(21, 22, 21, 0.94), rgba(10, 11, 11, 0.94));
  border: 1px solid rgba(255, 255, 255, 0.12);
  border-radius: 9px;
}
.module-grid .info-module {
  grid-row: span 2;
  min-height: 395px;
}
.module-grid article header {
  display: flex;
  align-items: center;
  gap: 10px;
}
.module-grid article header span {
  width: 34px;
  height: 34px;
  display: grid;
  place-items: center;
  color: #d1ad72;
  background: rgba(255, 255, 255, 0.035);
  border-radius: 50%;
  font-size: 19px;
}
.module-grid h2 {
  margin: 0;
  color: #ddc59c;
  font-size: 17px;
  font-weight: 500;
}
.module-grid ul {
  margin: 23px 0 0;
  padding: 0;
  display: grid;
  gap: 18px;
  list-style: none;
  color: rgba(228, 221, 211, 0.68);
  font-size: 13px;
}
.module-grid li {
  padding-bottom: 10px;
  border-bottom: 1px solid rgba(255, 255, 255, 0.055);
}
.module-grid article p {
  margin: 23px 0 0;
  color: rgba(226, 219, 209, 0.62);
  font-size: 13px;
  line-height: 2;
}
.graph-entry {
  width: 100%;
  height: 75px;
  margin-top: 16px;
  padding: 0 22px;
  display: grid;
  grid-template-columns: 42px 1fr 25px;
  align-items: center;
  text-align: left;
  color: #d8c5a7;
  background: linear-gradient(90deg, rgba(34, 67, 57, 0.46), rgba(14, 20, 18, 0.76));
  border: 1px solid rgba(87, 128, 112, 0.35);
  border-radius: 8px;
  cursor: pointer;
}
.graph-entry > span {
  color: #9ec5b6;
  font-size: 25px;
}
.graph-entry div {
  display: grid;
  gap: 5px;
}
.graph-entry strong {
  font-size: 14px;
  font-weight: 500;
}
.graph-entry small {
  color: rgba(223, 216, 206, 0.43);
  font-size: 10px;
}
.graph-entry b {
  font-size: 24px;
  font-weight: 300;
}
.graph-entry:hover {
  border-color: #7ba691;
  transform: translateY(-2px);
}
@media (max-width: 1050px) {
  .card-page {
    overflow: auto;
  }
  .card-layout {
    width: calc(100% - 40px);
    grid-template-columns: 1fr;
    gap: 0;
  }
  .artifact-column {
    height: 600px;
  }
  .knowledge-column {
    padding-bottom: 55px;
  }
}
@media (max-width: 620px) {
  .card-page {
    margin-top: -68px;
  }
  .card-nav {
    height: 68px;
    padding: 0 15px;
  }
  .card-nav > div strong {
    display: none;
  }
  .card-layout {
    width: calc(100% - 24px);
  }
  .artifact-column {
    height: 460px;
  }
  .title-row {
    flex-direction: column;
  }
  .title-row h1 {
    font-size: 34px;
  }
  .module-grid {
    grid-template-columns: 1fr;
  }
  .module-grid .info-module {
    grid-row: auto;
    min-height: 0;
  }
  .tag-row {
    flex-wrap: wrap;
  }
}
</style>
