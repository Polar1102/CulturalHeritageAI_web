import { beforeEach, describe, expect, it } from 'vitest'
import {
  RECOGNITION_STATUS,
  useRecognitionSession,
} from '../../src/stores/recognitionSession'

const session = useRecognitionSession()

beforeEach(() => session.clearRecognitionTask())

describe('识读任务状态机', () => {
  it('按准备、分析、失败、重试、成功顺序转换', () => {
    session.setRecognitionTask({ imageData: 'data:image/png;base64,AA==', category: 'mask' })
    expect(session.taskStatus.value).toBe(RECOGNITION_STATUS.READY)

    session.startRecognitionTask()
    expect(session.taskStatus.value).toBe(RECOGNITION_STATUS.ANALYZING)
    expect(session.currentTask.value.analysisStartedAt).toBeTruthy()

    session.failRecognitionTask('测试错误')
    expect(session.taskStatus.value).toBe(RECOGNITION_STATUS.ERROR)
    expect(session.currentTask.value.errorMessage).toBe('测试错误')

    session.retryRecognitionTask()
    expect(session.taskStatus.value).toBe(RECOGNITION_STATUS.READY)
    expect(session.currentTask.value.analysisStartedAt).toBeNull()

    session.startRecognitionTask()
    session.completeRecognitionTask('mask')
    expect(session.taskStatus.value).toBe(RECOGNITION_STATUS.SUCCESS)
    expect(session.hasRecognitionResult.value).toBe(true)
  })

  it('能够取消任务并持久化状态', () => {
    session.setRecognitionTask({ imageData: 'data:image/png;base64,AA==', category: 'auto' })
    session.cancelRecognitionTask()
    expect(session.taskStatus.value).toBe(RECOGNITION_STATUS.CANCELED)
    expect(JSON.parse(window.sessionStorage.getItem('heritage-recognition-task-v1')).status).toBe(
      RECOGNITION_STATUS.CANCELED,
    )
  })
})
