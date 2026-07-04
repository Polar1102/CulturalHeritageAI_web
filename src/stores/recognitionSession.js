import { readonly, ref } from 'vue'

const STORAGE_KEY = 'heritage-recognition-task-v1'

function readTask() {
  try {
    return JSON.parse(window.sessionStorage.getItem(STORAGE_KEY))
  } catch {
    return null
  }
}

const currentTask = ref(readTask())

function setRecognitionTask(task) {
  currentTask.value = { id: `TASK-${Date.now()}`, createdAt: new Date().toISOString(), ...task }
  try {
    window.sessionStorage.setItem(STORAGE_KEY, JSON.stringify(currentTask.value))
  } catch {
    // 大图超过浏览器会话容量时仍保留当前页面会话中的内存数据。
  }
  return currentTask.value
}

function updateRecognitionTask(patch) {
  if (!currentTask.value) return null
  currentTask.value = { ...currentTask.value, ...patch }
  try {
    window.sessionStorage.setItem(STORAGE_KEY, JSON.stringify(currentTask.value))
  } catch {
    // 同上，内存状态仍可供当前流程使用。
  }
  return currentTask.value
}

function clearRecognitionTask() {
  currentTask.value = null
  window.sessionStorage.removeItem(STORAGE_KEY)
}

export function useRecognitionSession() {
  return {
    currentTask: readonly(currentTask),
    setRecognitionTask,
    updateRecognitionTask,
    clearRecognitionTask,
  }
}
