import assert from 'node:assert/strict'
import { readFile } from 'node:fs/promises'
import { resolve, join } from 'node:path'
import process from 'node:process'
import { chromium } from 'playwright'

const samples = process.argv[2]
const account = process.env.WEB_TEST_ACCOUNT || 'webcheck_' + Date.now()
const password = process.env.WEB_TEST_PASSWORD
if (!password) throw new Error('Set WEB_TEST_PASSWORD for the local test account')
const title = 'Web联调 ' + account
const images = resolve('src/assets/images')
const browser = await chromium.launch({ channel: 'msedge' })
const page = await browser.newPage({ baseURL: 'http://127.0.0.1:5173' })
page.setDefaultTimeout(12000)
const submit = () => page.locator('form button[type=submit]').click()
try {
  await page.goto('/login?mode=register')
  await page.getByPlaceholder('用户名').fill(account)
  await page.getByPlaceholder('密码（不少于 6 位）', { exact: true }).fill(password)
  await page.getByPlaceholder('确认密码').fill(password)
  await page.getByRole('checkbox').check()
  const registered = page.waitForResponse(r => r.url().endsWith('/auth/register'))
  await submit()
  const response = await registered
  assert.ok(response.ok(), await response.text())
  const { userId } = await response.json()
  console.log(JSON.stringify({ account, userId }))
  await page.waitForURL('**/home')

  const cleanPage = await browser.newPage({ baseURL: 'http://127.0.0.1:5173' })
  await page.close()
  // Use a clean context for an independent login and all subsequent actions.
  await cleanPage.goto('/login')
  await cleanPage.getByPlaceholder('用户名').fill(account)
  await cleanPage.locator('input[autocomplete=current-password]').fill(password)
  await cleanPage.locator('form button[type=submit]').click()
  await cleanPage.waitForURL('**/home')
  await cleanPage.goto('/profile/works/publish')
  await cleanPage.locator('input[type=file]').setInputFiles(join(images, 'porcelain-vase.png'))
  await cleanPage.getByAltText('作品预览').waitFor()
  await cleanPage.getByPlaceholder('为作品取一个名字').fill(title)
  const published = cleanPage.waitForResponse(r => r.url().endsWith('/api/works') && r.request().method() === 'POST')
  await cleanPage.getByRole('button', { name: /确认发布/ }).click()
  const workResponse = await published
  assert.ok(workResponse.ok(), await workResponse.text())
  const { work_id: workId } = await workResponse.json()
  await cleanPage.getByText(title, { exact: true }).waitFor()
  await cleanPage.reload()
  await cleanPage.getByText(title, { exact: true }).waitFor()
  await cleanPage.goto('/gallery')
  await cleanPage.getByText(title, { exact: true }).waitFor()
  console.log(JSON.stringify({ workId, publicAndMine: true }))

  for (const [category, image] of [['瓷器', 'porcelain-vase.png'], ['刺绣', 'tie-dye-demo.png'], ['脸谱', 'home-hero-mask.png']]) {
    const expected = JSON.parse(await readFile(join(samples, category + '.json'), 'utf8'))
    await cleanPage.goto('/ai-generate')
    await cleanPage.locator('input[type=file]').setInputFiles(join(images, image))
    await cleanPage.getByRole('heading', { name: '已选择文物图片' }).waitFor()
    await cleanPage.getByRole('radio', { name: category, exact: true }).click()
    const predicted = cleanPage.waitForResponse(r => r.url().includes('/api/recognition/upload?'))
    await cleanPage.getByRole('button', { name: '开始识读' }).click()
    const prediction = await predicted
    assert.ok(prediction.ok(), await prediction.text())
    const result = await prediction.json()
    assert.equal(result.category, category)
    assert.deepEqual(result.results, expected.results)
    await cleanPage.getByRole('heading', { name: expected.results[0].path, exact: true }).waitFor()
    await cleanPage.goto('/profile?section=history')
    await cleanPage.getByRole('heading', { name: '识读历史' }).waitFor()
    await cleanPage.getByText(expected.results[0].path, { exact: true }).first().waitFor()
    await cleanPage.reload()
    await cleanPage.getByText(expected.results[0].path, { exact: true }).first().waitFor()
    console.log(JSON.stringify({ category, taskId: result.taskId, historyAfterReload: true }))
  }
  await cleanPage.goto('/knowledge')
  await cleanPage.getByRole('searchbox').fill('青花')
  await cleanPage.getByRole('button', { name: '开始搜索' }).click()
  await cleanPage.getByRole('link', { name: '青花瓷展示样例' }).waitFor()
  await cleanPage.goto('/work/101')
  await cleanPage.getByRole('button', { name: '加载作品图谱' }).click()
  await cleanPage.getByRole('navigation', { name: '知识图谱节点列表' }).getByRole('button', { name: '青花', exact: true }).click()
  await cleanPage.locator('.force-graph canvas').first().waitFor()
  console.log('Elasticsearch search and Neo4j graph passed')
} finally {
  await browser.close()
}
