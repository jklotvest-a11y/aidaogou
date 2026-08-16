import { mkdir, writeFile } from 'node:fs/promises'
import { catalog } from '../../frontend/src/catalog.js'

const outputDir = new URL('../knowledge-base/products/', import.meta.url)
await mkdir(outputDir, { recursive: true })

const text = (value, fallback) => String(value ?? '').trim() || fallback
const productNo = (product) => product.productNo || `SP20260626${String(product.id).padStart(4, '0')}`

for (const product of catalog) {
  const no = productNo(product)
  const description = text(product.description || product.desc, `${product.name}，${text(product.specs, '核心参数以商品详情页为准')}，适合${text(product.category, '日常')}使用。`)
  const specs = text(product.specs, '核心参数以商品详情页为准。')
  const packageInfo = text(product.packageInfo, '主机、说明书、电源适配器、保修卡，具体以实际发货清单为准。')
  const afterSale = text(product.afterSale, '支持 7 天无理由退换；质量问题按品牌官方政策享受保修服务。')
  const sellingPoints = text(product.sellingPoints, specs)
  const aiSummary = text(product.aiSummary, `${sellingPoints}，适合${text(product.category, '日常')}场景。`)
  const sourceStatus = text(product.sourceStatus, 'SEARCH_RESULT_NEEDS_LISTING_CONFIRM')
  const body = `# ${product.name}\n\n- 商品编号：${no}\n- 品牌：${text(product.brand, '—')}\n- 类目：${text(product.category, '—')}\n- 参考售价：¥${Number(product.price || 0).toFixed(2)}（仅作目录参考）\n- 目录库存快照：${product.stock ?? '—'}\n- 数据来源：${text(product.sourcePlatform, '商城商品目录')}公开检索参考\n- 来源链接：${text(product.sourceUrl, `catalog://${no}`)}\n- 复核状态：${sourceStatus}\n\n## 商品介绍\n\n${description}\n\n## 核心卖点\n\n${sellingPoints}\n\n## 规格参数\n\n${specs}\n\n## 包装清单\n\n${packageInfo}\n\n## 售后说明\n\n${afterSale}\n\n## AI 导购摘要\n\n${aiSummary}\n\n> 资料用途：作为 AI 导购知识库的初始商品资料。价格、库存、订单状态等实时信息必须通过 Function Tool 查询；具体 SKU、卖家授权、价格、库存和售后政策需在正式上架前人工复核。\n`
  const fileName = `product-${String(product.id).padStart(3, '0')}.md`
  await writeFile(new URL(fileName, outputDir), body, 'utf8')
}

const manifest = {
  generatedAt: new Date().toISOString(),
  productCount: catalog.length,
  documentCount: catalog.length * 4,
  source: 'frontend/src/catalog.js',
  note: '商品目录中的京东/拼多多链接是公开搜索结果参考，正式上架前需复核具体 SKU、卖家、价格、库存与图片授权。'
}
await writeFile(new URL('manifest.json', outputDir), `${JSON.stringify(manifest, null, 2)}\n`, 'utf8')
console.log(`generated ${manifest.productCount} product files / ${manifest.documentCount} knowledge documents`)
