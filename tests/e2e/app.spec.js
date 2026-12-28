import { expect, test } from '@playwright/test'

test('作品与分类共享业务编号时图谱显示两个节点', async ({ page }) => {
  await page.route('**/api/works/101/detail', (route) => route.fulfill({ json: {
    work_id: 101, user_id: 102, title: '测试作品', category: 'porcelain', is_public: true,
  } }))
  await page.route('**/api/works/101/comments', (route) => route.fulfill({ json: [] }))
  await page.route('**/api/graph/works/101/subgraph', (route) => route.fulfill({ json: [{
    graph: {
      nodes: [
        { id: 101, graph_id: 'work-node', properties: { title: '测试作品' } },
        { id: 101, graph_id: 'taxonomy-node', properties: { name: '青花分类' } },
      ],
      relationships: [{ source: 101, target: 101, graph_source: 'work-node', graph_target: 'taxonomy-node', type: '分类' }],
    },
  }] }))
  await page.goto('/work/101')
  await page.getByRole('button', { name: '加载作品图谱' }).click()
  const nodes = page.getByRole('navigation', { name: '知识图谱节点列表' })
  await expect(nodes.getByRole('button', { name: '测试作品' })).toBeVisible()
  await nodes.getByRole('button', { name: '青花分类' }).click()
  await expect(nodes.getByRole('button', { name: '青花分类' })).toHaveClass(/active/)
})

test('路由守卫和错误页面正常工作', async ({ page }) => {
  await page.goto('/ai-generate/analyzing')
  await expect(page).toHaveURL(/\/ai-generate\?reason=missing-task/)
  await expect(page.getByRole('heading', { name: '拖入一张文物图片' })).toBeVisible()

  await page.goto('/profile')
  await expect(page).toHaveURL(/\/login\?redirect=%2Fprofile|\/login\?redirect=\/profile/)

  await page.goto('/missing-page')
  await expect(page.getByRole('heading', { name: '页面未找到' })).toBeVisible()
})

test('识读页暴露经过约束的图片和摄像头入口', async ({ page }) => {
  await page.goto('/ai-generate')
  await expect(page.getByRole('button', { name: '相机拍摄' })).toBeVisible()
  await expect(page.locator('input[type="file"]')).toHaveAttribute(
    'accept',
    'image/jpeg,image/png,image/webp',
  )
})

test('成功任务可以进入可交互知识图谱', async ({ page }) => {
  await page.addInitScript(() => {
    sessionStorage.setItem(
      'heritage-recognition-task-v1',
      JSON.stringify({
        id: 'TASK-E2E',
        imageData: 'data:image/gif;base64,R0lGODlhAQABAAAAACw=',
        category: 'porcelain',
        resultCategory: 'porcelain',
        status: 'success',
        analyzedAt: new Date().toISOString(),
      }),
    )
  })
  await page.goto('/ai-generate/analyzing')
  await expect(page).toHaveURL(/\/ai-generate\/result\?category=porcelain/)
  await page.goto('/ai-generate/result/knowledge-graph?category=porcelain')
  await expect(page.getByRole('heading', { name: '青花瓷知识关系图谱' })).toBeVisible()
  await expect(page.getByRole('navigation', { name: '知识图谱节点列表' })).toBeVisible()
  await page.getByRole('button', { name: '景德镇', exact: true }).click()
  await expect(page.getByText('当前节点')).toBeVisible()
})
