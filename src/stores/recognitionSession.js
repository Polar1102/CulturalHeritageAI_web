import { computed, readonly, ref } from 'vue'

const STORAGE_KEY = 'heritage-recognition-task-v1'

export const RECOGNITION_STATUS = Object.freeze({
  READY: 'ready',
  ANALYZING: 'analyzing',
  SUCCESS: 'success',
  DEGRADED: 'degraded',
  ERROR: 'error',
  CANCELED: 'canceled',
})

function normalizeTask(task) {
  if (!task || typeof task !== 'object') return null
  const status = task.status || (task.analyzedAt ? RECOGNITION_STATUS.SUCCESS : RECOGNITION_STATUS.READY)
  return { ...task, status }
}

function readTask() {
  try {
    return normalizeTask(JSON.parse(window.sessionStorage.getItem(STORAGE_KEY)))
  } catch {
    return null
  }
}

const currentTask = ref(readTask())
const taskStatus = computed(() => currentTask.value?.status || 'idle')
const hasRunnableTask = computed(
  () =>
    Boolean(currentTask.value?.imageData) &&
    [RECOGNITION_STATUS.READY, RECOGNITION_STATUS.ANALYZING, RECOGNITION_STATUS.ERROR, RECOGNITION_STATUS.DEGRADED].includes(
      currentTask.value?.status,
    ),
)
const hasRecognitionResult = computed(
  () => currentTask.value?.status === RECOGNITION_STATUS.SUCCESS && Boolean(currentTask.value?.analyzedAt),
)

function persistTask(task) {
  currentTask.value = task
  try {
    if (task) window.sessionStorage.setItem(STORAGE_KEY, JSON.stringify(task))
    else window.sessionStorage.removeItem(STORAGE_KEY)
  } catch {
    // 大图超过浏览器会话容量时仍保留当前页面会话中的内存数据。
  }
  return currentTask.value
}

function setRecognitionTask(task) {
  return persistTask({
    id: `TASK-${crypto.randomUUID()}`,
    createdAt: new Date().toISOString(),
    status: task.analyzedAt ? RECOGNITION_STATUS.SUCCESS : RECOGNITION_STATUS.READY,
    errorMessage: '',
    ...task,
  })
}

function updateRecognitionTask(patch) {
  if (!currentTask.value) return null
  return persistTask({ ...currentTask.value, ...patch })
}

function startRecognitionTask() {
  if (!currentTask.value?.imageData) return null
  if (currentTask.value.status === RECOGNITION_STATUS.SUCCESS) return currentTask.value
  return updateRecognitionTask({
    status: RECOGNITION_STATUS.ANALYZING,
    analysisStartedAt: currentTask.value.analysisStartedAt || new Date().toISOString(),
    errorMessage: '',
  })
}

function completeRecognitionTask(resultCategory) {
  if (!currentTask.value) return null
  return updateRecognitionTask({
    status: RECOGNITION_STATUS.SUCCESS,
    resultCategory,
    analyzedAt: new Date().toISOString(),
    errorMessage: '',
  })
}

function failRecognitionTask(message = '识读过程中发生错误') {
  if (!currentTask.value) return null
  return updateRecognitionTask({
    status: RECOGNITION_STATUS.ERROR,
    errorMessage: message,
    failedAt: new Date().toISOString(),
  })
}

function cancelRecognitionTask() {
  if (!currentTask.value) return null
  return updateRecognitionTask({
    status: RECOGNITION_STATUS.CANCELED,
    canceledAt: new Date().toISOString(),
  })
}

function retryRecognitionTask() {
  if (!currentTask.value?.imageData) return null
  return updateRecognitionTask({
    status: RECOGNITION_STATUS.READY,
    analysisStartedAt: null,
    ...(currentTask.value.status === RECOGNITION_STATUS.DEGRADED
      ? { id: `TASK-${crypto.randomUUID()}`, backendTaskId: null } : {}),
    analyzedAt: null,
    resultCategory: null,
    errorMessage: '',
    failedAt: null,
    canceledAt: null,
  })
}

function clearRecognitionTask() {
  persistTask(null)
}

export function useRecognitionSession() {
  return {
    currentTask: readonly(currentTask),
    taskStatus: readonly(taskStatus),
    hasRunnableTask: readonly(hasRunnableTask),
    hasRecognitionResult: readonly(hasRecognitionResult),
    setRecognitionTask,
    updateRecognitionTask,
    startRecognitionTask,
    completeRecognitionTask,
    failRecognitionTask,
    cancelRecognitionTask,
    retryRecognitionTask,
    clearRecognitionTask,
  }
}
