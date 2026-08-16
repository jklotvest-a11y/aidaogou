import fs from 'node:fs/promises'
import path from 'node:path'

const appRoot = '/Users/tower/jie/aidaogou'
const assetDir = path.join(appRoot, 'frontend/public/assets/products')
const catalogPath = path.join(appRoot, 'frontend/src/catalog.js')
const manifestPath = path.join(appRoot, 'data/marketplace-import/catalog-140-image-manifest.json')

const jdItemOverrides = new Map([
  [8, '100146132190'],
  [9, '100149996442'],
  [93, '100312115978'],
  [98, '100199460266'],
  [101, '100142816794'],
  [105, '100078429351'],
  [107, '100155299370']
])

const sleep = (ms) => new Promise((resolve) => setTimeout(resolve, ms))
const userAgent = 'Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/537.36 Chrome/126 Safari/537.36'

async function loadCatalog () {
  const source = await fs.readFile(catalogPath, 'utf8')
  const body = source.slice(source.indexOf('['), source.lastIndexOf(']') + 1)
  return Function(`return (${body})`)()
}

function unescapeHtml (value) {
  return value
    .replaceAll('&quot;', '"')
    .replaceAll('\\/', '/')
    .replaceAll('&amp;', '&')
    .replaceAll('&#39;', "'")
}

async function fetchJdImage (jdId) {
  const response = await fetch(`https://item.m.jd.com/product/${jdId}.html`, {
    headers: { 'user-agent': 'Mozilla/5.0 (iPhone; CPU iPhone OS 15_0 like Mac OS X) AppleWebKit/605.1.15 Mobile Safari/605.1.15' }
  })
  const html = await response.text()
  const raw = html.match(/id="firstImg"[^>]*src="([^"]+)"/i)?.[1] || html.match(/"imageurl":"([^"]+)"/i)?.[1]
  if (!raw) return null
  return raw.startsWith('//') ? `https:${raw}` : raw
}

async function searchImage (product) {
  const query = `${product.brand} ${product.name} product photo`
  const response = await fetch(`https://yandex.com/images/search?text=${encodeURIComponent(query)}`, {
    headers: { 'user-agent': userAgent, 'accept-language': 'en-US,en;q=0.9' }
  })
  if (!response.ok) throw new Error(`image search ${response.status}`)
  const html = unescapeHtml(await response.text())
  const urls = [...html.matchAll(/"img_href":"(https?:[^"\\]+)"/g)].map((match) => match[1])
  return { query, urls: [...new Set(urls)] }
}

function extensionFor (contentType, sourceUrl) {
  const type = (contentType || '').toLowerCase().split(';')[0]
  if (type === 'image/webp') return '.webp'
  if (type === 'image/png') return '.png'
  if (type === 'image/avif') return '.avif'
  if (type === 'image/gif') return '.gif'
  if (type === 'image/jpeg' || type === 'image/jpg') return '.jpg'
  const suffix = path.extname(new URL(sourceUrl).pathname).toLowerCase()
  return ['.jpg', '.jpeg', '.png', '.webp', '.avif', '.gif'].includes(suffix) ? suffix : '.jpg'
}

async function downloadImage (sourceUrl, id) {
  const controller = new AbortController()
  const timer = setTimeout(() => controller.abort(), 12000)
  try {
    const response = await fetch(sourceUrl, { headers: { 'user-agent': userAgent, referer: 'https://yandex.com/' }, signal: controller.signal })
    if (!response.ok) throw new Error(`image ${response.status}`)
    const contentType = response.headers.get('content-type') || ''
    if (!contentType.toLowerCase().startsWith('image/')) throw new Error(`not image: ${contentType}`)
    const bytes = new Uint8Array(await response.arrayBuffer())
    if (bytes.byteLength < 2000 || bytes.byteLength > 8_000_000) throw new Error(`unexpected size: ${bytes.byteLength}`)
    const extension = extensionFor(contentType, sourceUrl)
    const filename = `product-${String(id).padStart(3, '0')}${extension}`
    await fs.writeFile(path.join(assetDir, filename), bytes)
    return { filename, bytes: bytes.byteLength, contentType }
  } finally {
    clearTimeout(timer)
  }
}

await fs.mkdir(assetDir, { recursive: true })
const catalog = await loadCatalog()
const processProduct = async (product) => {
  const base = {
    id: product.id,
    name: product.name,
    brand: product.brand,
    category: product.category,
    platform: product.sourcePlatform,
    listingUrl: product.sourceUrl,
    status: 'IMAGE_PENDING_LISTING_REVIEW',
    imagePath: '',
    imageSourceUrl: '',
    query: `${product.brand} ${product.name} product photo`,
    note: '图片已按商品关键词检索并本地化；上线前请复核型号、版本与授权。'
  }
  try {
    const jdId = jdItemOverrides.get(product.id)
    let candidates = []
    let searchQuery = base.query
    if (jdId) {
      const exact = await fetchJdImage(jdId)
      if (exact) {
        candidates = [exact]
        searchQuery = `京东商品页 ${jdId}`
      }
    }
    if (!candidates.length) {
      const search = await searchImage(product)
      candidates = search.urls.slice(0, 8)
      searchQuery = search.query
    }
    for (const candidate of candidates) {
      try {
        const downloaded = await downloadImage(candidate, product.id)
        base.status = jdId ? 'IMAGE_DOWNLOADED_JD_ITEM' : 'IMAGE_DOWNLOADED_IMAGE_SEARCH'
        base.imagePath = `/assets/products/${downloaded.filename}`
        base.imageSourceUrl = candidate
        base.bytes = downloaded.bytes
        base.contentType = downloaded.contentType
        break
      } catch (error) {
        base.lastError = error.message
      }
    }
    base.query = searchQuery
  } catch (error) {
    base.lastError = error.message
  }
  console.log(`${String(product.id).padStart(3, '0')} ${base.status} ${product.name}${base.imagePath ? ` -> ${base.imagePath}` : ''}`)
  await sleep(80)
  return base
}

const manifest = new Array(catalog.length)
let cursor = 0
const worker = async () => {
  while (true) {
    const index = cursor++
    if (index >= catalog.length) return
    manifest[index] = await processProduct(catalog[index])
  }
}
await Promise.all(Array.from({ length: 6 }, worker))

await fs.writeFile(manifestPath, `${JSON.stringify({ generatedAt: new Date().toISOString(), count: manifest.length, items: manifest }, null, 2)}\n`)
const downloaded = manifest.filter((item) => item.imagePath)
console.log(`Downloaded ${downloaded.length}/${manifest.length} images; manifest: ${manifestPath}`)
