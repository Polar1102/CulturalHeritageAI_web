import { createServer } from 'node:http'
import { readFile } from 'node:fs/promises'
import { join } from 'node:path'
import process from 'node:process'

const directory = process.argv[2]
const categories = ['瓷器', '刺绣', '脸谱']
const fixtures = new Map(await Promise.all(categories.map(async (category) => [
  category, JSON.parse(await readFile(join(directory, category + '.json'), 'utf8')),
])))

createServer(async (req, res) => {
  const send = (status, data) => {
    res.writeHead(status, { 'Content-Type': 'application/json; charset=utf-8' })
    res.end(JSON.stringify(data))
  }
  if (req.method === 'GET' && req.url === '/health') return send(200, { mode: 'fixture-replay' })
  if (req.method !== 'POST' || req.url !== '/predict/file') return send(404, {})
  try {
    const form = await new Response(ReadableStream.from(req), {
      headers: { 'Content-Type': req.headers['content-type'] },
    }).formData()
    const file = form.get('file')
    const category = form.get('category')
    if (!(file instanceof File) || !file.size) return send(422, { detail: '缺少图片' })
    if (file.size > 8 * 1024 * 1024) return send(413, { detail: '图片过大' })
    if (category !== null && !fixtures.has(category)) return send(422, { detail: '品类无效' })
    return send(200, fixtures.get(category) ?? { category: '未知', results: [], score_type: 'uncalibrated_estimate' })
  } catch {
    return send(422, { detail: '无法读取图片请求' })
  }
}).listen(18082, '127.0.0.1')
