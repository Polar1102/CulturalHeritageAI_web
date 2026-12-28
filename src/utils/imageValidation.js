const IMAGE_TYPES = {
  jpeg: 'image/jpeg',
  png: 'image/png',
  webp: 'image/webp',
}

function detectImageType(bytes) {
  if (bytes[0] === 0xff && bytes[1] === 0xd8 && bytes[2] === 0xff) return IMAGE_TYPES.jpeg
  if (
    bytes[0] === 0x89 &&
    bytes[1] === 0x50 &&
    bytes[2] === 0x4e &&
    bytes[3] === 0x47 &&
    bytes[4] === 0x0d &&
    bytes[5] === 0x0a &&
    bytes[6] === 0x1a &&
    bytes[7] === 0x0a
  )
    return IMAGE_TYPES.png
  const riff = String.fromCharCode(...bytes.slice(0, 4))
  const webp = String.fromCharCode(...bytes.slice(8, 12))
  if (riff === 'RIFF' && webp === 'WEBP') return IMAGE_TYPES.webp
  return ''
}

async function readDimensions(file) {
  if ('createImageBitmap' in window) {
    try {
      const bitmap = await createImageBitmap(file)
      const dimensions = { width: bitmap.width, height: bitmap.height }
      bitmap.close()
      return dimensions
    } catch {
      // 部分浏览器无法用 createImageBitmap 解码带特殊色彩配置的图片，继续使用 Image 回退。
    }
  }

  const url = URL.createObjectURL(file)
  try {
    return await new Promise((resolve, reject) => {
      const image = new Image()
      image.onload = () => resolve({ width: image.naturalWidth, height: image.naturalHeight })
      image.onerror = () => reject(new Error('图片无法解码，请检查文件是否损坏'))
      image.src = url
    })
  } finally {
    URL.revokeObjectURL(url)
  }
}

export async function validateImageFile(
  file,
  { maxBytes = 12 * 1024 * 1024, minWidth = 320, minHeight = 320, maxPixels = 40_000_000 } = {},
) {
  if (!(file instanceof Blob)) throw new Error('请选择图片文件')
  if (file.size === 0) throw new Error('图片文件为空')
  if (file.size > maxBytes) throw new Error(`图片大小不能超过 ${Math.round(maxBytes / 1024 / 1024)}MB`)

  const header = new Uint8Array(await file.slice(0, 12).arrayBuffer())
  const detectedType = detectImageType(header)
  if (!detectedType) throw new Error('仅支持 JPG、PNG 或 WebP 图片')
  const declaredType = file.type === 'image/jpg' ? 'image/jpeg' : file.type
  if (declaredType && declaredType !== detectedType) throw new Error('图片扩展信息与实际格式不一致')

  let dimensions
  try {
    dimensions = await readDimensions(file)
  } catch (error) {
    throw new Error(error instanceof Error ? error.message : '图片无法读取', { cause: error })
  }
  if (dimensions.width < minWidth || dimensions.height < minHeight)
    throw new Error(`图片分辨率不能低于 ${minWidth}×${minHeight}`)
  if (dimensions.width * dimensions.height > maxPixels)
    throw new Error(`图片像素过大，上限为 ${maxPixels.toLocaleString('zh-CN')} 像素`)

  return { ...dimensions, type: detectedType }
}

export function readFileAsDataUrl(file) {
  return new Promise((resolve, reject) => {
    const reader = new FileReader()
    reader.addEventListener('load', () => resolve(String(reader.result || '')), { once: true })
    reader.addEventListener('error', () => reject(new Error('图片读取失败')), { once: true })
    reader.readAsDataURL(file)
  })
}
