<script setup>
import { computed, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import {
  getRecognitionKnowledgeCard,
  getRecognitionResult,
  resolveHeritageImage,
} from '../../data/heritageContent'
import { useRecognitionSession } from '../../stores/recognitionSession'
import { request } from '../../api/request'
import { useModalFocus } from '../../composables/useModalFocus'

const route = useRoute()
const router = useRouter()
const { currentTask } = useRecognitionSession()
const saving = ref(false)
const showFeedback = ref(false)
const feedbackDialog = ref(null)
const feedback = reactive({ type: 'correct', note: '' })
const category = computed(
  () => currentTask.value?.resultCategory || String(route.query.category || 'porcelain'),
)
const result = computed(() => getRecognitionResult(category.value))
const card = computed(() => getRecognitionKnowledgeCard(category.value))
const resultImage = computed(
  () => currentTask.value?.imageData || resolveHeritageImage(result.value.imageKey),
)
const candidates = computed(() => currentTask.value?.results || [])
const primary = computed(() => candidates.value[0])
const hasPrediction = computed(() => primary.value && Number(primary.value.confidence) > 0)
const replay = import.meta.env.VITE_RECOGNITION_REPLAY === 'true'
const percent = (confidence) => Math.round(Number(confidence) * 100)
const feedbackOptions = [
  { id: 'correct', label: '正确' },
  { id: 'partial', label: '部分正确' },
  { id: 'wrong', label: '错误' },
]

function closeFeedback() {
  showFeedback.value = false
}

useModalFocus(showFeedback, feedbackDialog, closeFeedback)

function openFeedback(type) {
  feedback.type = type
  feedback.note = ''
  showFeedback.value = true
}

async function sendFeedback() {
  if (saving.value || !currentTask.value?.backendTaskId) return
  if (feedback.type !== 'correct' && !feedback.note.trim())
    return ElMessage.warning('请补充需要修正的内容')
  saving.value = true
  try {
    await request.put(`/recognition-tasks/${currentTask.value.backendTaskId}`, {
      user_feedback: feedback.type, feedback_text: feedback.note.trim(),
    })
    closeFeedback()
    ElMessage.success('反馈已提交，可在个人中心查看')
  } catch (error) {
    ElMessage.error(error.message)
  } finally {
    saving.value = false
  }
}
</script>

<template>
  <main class="result-page">
    <div class="result-shell">
      <button class="restart" type="button" @click="router.push('/ai-generate')">‹ 重新识读</button>
      <div class="result-layout">
        <section class="artifact-view">
          <img
            :src="resultImage"
            :style="{ objectPosition: result.position }"
            alt="本次识读图片"
          />
          <div class="artifact-glow"></div>
        </section>

        <section class="result-panel">
          <header><h1>识读结果</h1></header>
          <div class="primary-result">
            <small>{{ hasPrediction ? (replay ? '交付样例回放 · 匹配度最高' : '匹配度最高') : '识读状态' }}</small>
            <div>
              <h2>{{ primary?.path || '暂无识读结果' }}</h2>
              <strong v-if="hasPrediction">{{ percent(primary.confidence) }}% <span>置信度</span></strong>
            </div>
          </div>
          <div class="alternatives">
            <button v-for="(item, index) in candidates.slice(1, 3)" :key="index" type="button" disabled>
              <span>{{ index + 2 }}</span>
              <p>{{ item.path }}</p>
              <b>{{ percent(item.confidence) }}%</b>
            </button>
          </div>

          <div v-if="currentTask?.backendTaskId" class="feedback-row">
            <span>结果反馈</span
            ><button
              v-for="option in feedbackOptions"
              :key="option.id"
              type="button"
              @click="openFeedback(option.id)"
            >
              {{ option.id === 'correct' ? '✓' : option.id === 'partial' ? '▣' : '×' }}
              {{ option.label }}
            </button>
          </div>

          <section v-if="hasPrediction && category !== 'auto'" class="knowledge-summary">
            <h2>品类知识示例</h2>
            <article>
              <span>◎</span><strong>文化寓意</strong>
              <p>{{ card.culture }}</p>
            </article>
            <article>
              <span>♨</span><strong>工艺线索</strong>
              <p>{{ card.technique }}</p>
            </article>
            <article>
              <span>⌘</span><strong>基本信息</strong>
              <p>{{ card.basic.slice(0, 3).join('；') }}</p>
            </article>
            <footer>
              <button
                type="button"
                @click="router.push({ name: 'recognition-card', query: { category } })"
              >
                查看知识卡片 ▣</button
              ><button
                type="button"
                @click="router.push({ name: 'recognition-graph', query: { category } })"
              >
                查看品类示例图谱 ⌘
              </button>
            </footer>
          </section>
        </section>
      </div>
    </div>

    <Transition name="fade"
      ><div v-if="showFeedback" class="feedback-backdrop" @click.self="closeFeedback">
        <form ref="feedbackDialog" class="feedback-dialog" role="dialog" aria-modal="true" aria-labelledby="feedback-title" tabindex="-1" @submit.prevent="sendFeedback">
          <header>
            <div>
              <span>RESULT FEEDBACK</span>
              <h2 id="feedback-title">反馈识读结果</h2>
            </div>
            <button type="button" aria-label="关闭反馈窗口" @click="closeFeedback">×</button>
          </header>
          <p>反馈将同步至个人中心的“反馈记录”。</p>
          <div class="feedback-options">
            <label
              v-for="item in feedbackOptions"
              :key="item.id"
              :class="{ active: feedback.type === item.id }"
              ><input v-model="feedback.type" type="radio" :value="item.id" /><span>{{
                item.label
              }}</span></label
            >
          </div>
          <label class="feedback-note"
            ><span>补充说明</span
            ><textarea
              v-model="feedback.note"
              rows="4"
              maxlength="160"
              placeholder="指出需要修正的年代、品类、纹样或人物信息"
            ></textarea>
          </label>
          <footer>
            <button type="button" @click="closeFeedback">取消</button
            ><button type="submit" :disabled="saving">提交反馈</button>
          </footer>
        </form>
      </div></Transition
    >
  </main>
</template>

<style scoped>
.result-page {
  position: relative;
  min-height: calc(100vh - 1px);
  margin-top: -78px;
  color: #ddd5c9;
  background: radial-gradient(circle at 22% 52%, rgba(72, 83, 79, 0.13), transparent 30%), #050606;
}
.result-shell {
  width: min(calc(100% - 80px), 1600px);
  margin: auto;
  padding: 105px 0 42px;
}
.restart {
  height: 35px;
  color: #d0bea2;
  background: transparent;
  border: 0;
  cursor: pointer;
}
.restart:hover {
  color: #e4b979;
}
.result-layout {
  min-height: 760px;
  display: grid;
  grid-template-columns: minmax(500px, 0.95fr) minmax(620px, 1.05fr);
  gap: 35px;
}
.artifact-view {
  position: relative;
  min-height: 710px;
  display: grid;
  place-items: center;
  overflow: hidden;
}
.artifact-view::before {
  position: absolute;
  inset: 4% 0;
  background: radial-gradient(ellipse at center, rgba(84, 99, 94, 0.2), transparent 62%);
  content: '';
}
.artifact-view img {
  position: relative;
  z-index: 1;
  width: 100%;
  height: 100%;
  object-fit: contain;
  filter: brightness(0.83) saturate(0.86) drop-shadow(0 25px 32px rgba(0, 0, 0, 0.55));
}
.artifact-glow {
  position: absolute;
  bottom: 8%;
  left: 15%;
  right: 15%;
  height: 70px;
  background: rgba(154, 168, 160, 0.13);
  filter: blur(28px);
  border-radius: 50%;
}
.result-panel {
  margin-top: 0;
  padding: 25px;
  background: linear-gradient(145deg, rgba(20, 21, 20, 0.96), rgba(9, 10, 10, 0.97));
  border: 1px solid rgba(255, 255, 255, 0.13);
  border-radius: 11px;
}
.result-panel > header {
  height: 47px;
  border-bottom: 1px solid rgba(255, 255, 255, 0.09);
}
.result-panel > header h1 {
  margin: 0;
  color: #d9b57d;
  font-size: 18px;
  font-weight: 500;
}
.primary-result {
  padding: 15px 0 13px;
}
.primary-result small {
  color: rgba(224, 217, 207, 0.5);
  font-size: 10px;
}
.primary-result > div {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 20px;
}
.primary-result h2 {
  margin: 10px 0;
  color: #eee8de;
  font-size: 23px;
  font-weight: 400;
}
.primary-result strong {
  flex: none;
  color: #dfb877;
  font-family: Georgia, serif;
  font-size: 30px;
  font-weight: 400;
}
.primary-result strong span {
  font-family: inherit;
  font-size: 10px;
}
.alternatives {
  display: grid;
  gap: 6px;
}
.alternatives button {
  height: 43px;
  padding: 0 15px;
  display: grid;
  grid-template-columns: 30px 1fr 55px 20px;
  align-items: center;
  text-align: left;
  color: rgba(224, 217, 207, 0.55);
  background: rgba(255, 255, 255, 0.015);
  border: 1px solid rgba(255, 255, 255, 0.1);
  border-radius: 6px;
  cursor: pointer;
}
.alternatives button p {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.alternatives button b {
  font-weight: 400;
}
.feedback-row {
  min-height: 70px;
  display: flex;
  align-items: center;
  gap: 12px;
}
.feedback-row > span {
  margin-right: 8px;
  color: #cbaa78;
  font-size: 12px;
}
.feedback-row button {
  height: 37px;
  padding: 0 17px;
  color: #d8d0c4;
  background: transparent;
  border: 1px solid rgba(255, 255, 255, 0.15);
  border-radius: 6px;
  cursor: pointer;
}
.feedback-row button:hover {
  color: #18120c;
  background: #d8b67d;
  border-color: #d8b67d;
}
.knowledge-summary {
  overflow: hidden;
  border: 1px solid rgba(255, 255, 255, 0.09);
  border-radius: 8px;
}
.knowledge-summary > h2 {
  height: 40px;
  margin: 0;
  padding: 0 14px;
  display: flex;
  align-items: center;
  color: #d8b279;
  background: rgba(255, 255, 255, 0.018);
  font-size: 15px;
  font-weight: 500;
}
.knowledge-summary article {
  min-height: 52px;
  padding: 8px 14px;
  display: grid;
  grid-template-columns: 28px 85px 1fr;
  align-items: center;
  border-top: 1px solid rgba(255, 255, 255, 0.06);
}
.knowledge-summary article > span {
  color: #d0a767;
}
.knowledge-summary article strong {
  color: #d9c8ae;
  font-size: 12px;
}
.knowledge-summary article p {
  margin: 0;
  overflow: hidden;
  color: rgba(224, 217, 207, 0.48);
  font-size: 10px;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.knowledge-summary footer {
  padding: 12px 14px;
  display: flex;
  gap: 10px;
  border-top: 1px solid rgba(255, 255, 255, 0.07);
}
.knowledge-summary footer button {
  height: 44px;
  flex: 1;
  color: #d3af76;
  background: transparent;
  border: 1px solid rgba(205, 162, 98, 0.35);
  border-radius: 6px;
  cursor: pointer;
}
.knowledge-summary footer button:first-child {
  color: #18120c;
  background: #d8b77f;
}
.knowledge-summary footer button:hover {
  transform: translateY(-2px);
}
.feedback-backdrop {
  position: fixed;
  inset: 0;
  z-index: 12000;
  display: grid;
  place-items: center;
  background: rgba(0, 0, 0, 0.76);
  backdrop-filter: blur(6px);
}
.feedback-dialog {
  width: min(92vw, 550px);
  padding: 27px;
  color: #ddd4c7;
  background: #141413;
  border: 1px solid rgba(210, 168, 103, 0.4);
  border-radius: 11px;
}
.feedback-dialog header {
  display: flex;
  justify-content: space-between;
}
.feedback-dialog header span {
  color: #937953;
  font-size: 9px;
  letter-spacing: 2px;
}
.feedback-dialog h2 {
  margin: 6px 0 0;
  color: #dfbd85;
  font-size: 23px;
}
.feedback-dialog header > button {
  color: #ddd3c5;
  background: none;
  border: 0;
  font-size: 25px;
  cursor: pointer;
}
.feedback-dialog > p {
  color: rgba(225, 218, 208, 0.48);
  font-size: 11px;
}
.feedback-options {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 9px;
  margin: 19px 0;
}
.feedback-options label {
  height: 52px;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  background: #090a0a;
  border: 1px solid rgba(255, 255, 255, 0.12);
  border-radius: 6px;
  cursor: pointer;
}
.feedback-options label.active {
  color: #dfb878;
  border-color: #caa063;
}
.feedback-options input {
  accent-color: #caa063;
}
.feedback-note {
  display: grid;
  gap: 8px;
  color: #cfc1ac;
  font-size: 12px;
}
.feedback-note textarea {
  padding: 12px;
  color: #eee5d8;
  background: #090a0a;
  border: 1px solid rgba(255, 255, 255, 0.14);
  border-radius: 6px;
  outline: 0;
  resize: vertical;
}
.feedback-dialog footer {
  margin-top: 18px;
  display: flex;
  justify-content: flex-end;
  gap: 10px;
}
.feedback-dialog footer button {
  height: 39px;
  padding: 0 18px;
  color: #d5b47d;
  background: transparent;
  border: 1px solid rgba(205, 162, 98, 0.35);
  border-radius: 6px;
}
.feedback-dialog footer button:last-child {
  color: #17120c;
  background: #d8b57c;
}
.fade-enter-active,
.fade-leave-active {
  transition: opacity 0.2s;
}
.fade-enter-from,
.fade-leave-to {
  opacity: 0;
}
@media (max-width: 1100px) {
  .result-page {
    overflow: auto;
  }
  .result-shell {
    width: calc(100% - 40px);
    padding-top: 95px;
  }
  .result-layout {
    grid-template-columns: 1fr;
  }
  .artifact-view {
    min-height: 580px;
  }
  .result-panel {
    margin-bottom: 45px;
  }
}
@media (max-width: 620px) {
  .result-page {
    margin-top: -68px;
  }
  .result-shell {
    width: calc(100% - 24px);
    padding-top: 82px;
  }
  .artifact-view {
    min-height: 420px;
  }
  .result-panel {
    padding: 17px;
  }
  .primary-result > div {
    align-items: flex-start;
    flex-direction: column;
  }
  .primary-result h2 {
    font-size: 18px;
  }
  .feedback-row {
    align-items: stretch;
    flex-wrap: wrap;
  }
  .feedback-row > span {
    width: 100%;
  }
  .knowledge-summary article {
    grid-template-columns: 24px 75px 1fr;
  }
  .knowledge-summary footer {
    flex-direction: column;
  }
  .feedback-options {
    grid-template-columns: 1fr;
  }
}
</style>
