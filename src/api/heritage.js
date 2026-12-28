import { getAccessToken, request, resolveApiAssetUrl } from './request'

const tags = { porcelain: '瓷器', embroidery: '刺绣', mask: '脸谱' }
export const fromApiCategory = (category) => category === 'facepaint' ? 'mask' : category
export const toApiCategory = (category) => category === 'mask' ? 'facepaint' : category

export function mapWork(row) {
  const category = fromApiCategory(row.category)
  return {
    id: row.work_id, category, tag: tags[category] || row.category,
    title: row.title, author: row.username || `用户 ${row.user_id}`,
    imageUrl: resolveApiAssetUrl(row.image_path), imagePath: row.image_path,
    position: 'center', description: row.description || '', path: tags[category] || '',
    likes: Number(row.like_count || 0), views: Number(row.view_count || 0),
    visibility: row.is_public === false || row.is_public === 0 ? 'private' : 'public',
    date: String(row.created_at || '').replace('T', ' '),
    type: 'work',
    keywords: parseKeywords(row.keywords),
  }
}

function parseKeywords(value) {
  try {
    const words = typeof value === 'string' ? JSON.parse(value) : value
    return Array.isArray(words) ? words : []
  } catch {
    return []
  }
}

export async function uploadImage(file, signal) {
  const body = new FormData()
  body.append('file', file)
  return (await request.post('/upload', body, { signal })).url
}

export async function getWorkImage(work, signal) {
  if (work.visibility !== 'private' || !work.imagePath?.startsWith('/uploads/')) return work.imageUrl
  const response = await fetch(work.imageUrl, {
    headers: { Authorization: `Bearer ${getAccessToken()}` }, signal,
  })
  if (!response.ok) throw new Error('无法读取私密作品图片')
  return URL.createObjectURL(await response.blob())
}

export function recognitionResults(value) {
  const parsed = recognitionPayload(value)
  const results = Array.isArray(parsed) ? parsed : parsed?.results
  return Array.isArray(results) ? results.filter((item) => typeof item?.path === 'string') : []
}

export function recognitionPayload(value) {
  try {
    return typeof value === 'string' ? JSON.parse(value) : value
  } catch {
    return null
  }
}
