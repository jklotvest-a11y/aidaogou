package com.aidaogou.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.LinkedHashSet;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import org.springframework.jdbc.BadSqlGrammarException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Knowledge documents and chunks used by the management RAG console.
 *
 * The compatibility migration adds the richer management fields to the
 * original knowledge_document/knowledge_chunk tables. The service still
 * reads the original columns when an older local database has not run the
 * migration yet, so the frontend can be previewed before Docker is rebuilt.
 */
@Service
public class KnowledgeDocumentService {
  // One source document per call keeps MiniMax's structured output simple and reliable.
  private static final int MODEL_CHUNK_BATCH_SIZE = 1;
  private final JdbcTemplate jdbc;
  private final ModelConfigService modelConfigs;
  private final ObjectMapper json = new ObjectMapper();
  private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
  private final Object embeddingLock = new Object();
  private final Object chunkingLock = new Object();
  private volatile EmbeddingJob embeddingJob = EmbeddingJob.idle();
  private volatile ChunkingJob chunkingJob = ChunkingJob.idle();

  public KnowledgeDocumentService(JdbcTemplate jdbc, ModelConfigService modelConfigs) {
    this.jdbc = jdbc;
    this.modelConfigs = modelConfigs;
  }

  public List<Map<String, Object>> list(String productName, String title, String knowledgeType, String sourceType, String status) {
    try {
      StringBuilder sql = new StringBuilder("select d.id,d.product_id,d.product_no,d.product_name,d.cover_url,d.title,d.knowledge_type,d.source_type,d.status,d.sort_order,d.updated_at,d.file_name,d.source_url,d.file_url,d.content from knowledge_document d where d.library_scope='商品知识库'");
      List<Object> args = new ArrayList<>();
      appendDocumentFilters(sql, args, productName, title, knowledgeType, sourceType, status);
      sql.append(" order by d.sort_order asc,d.id asc");
      return jdbc.queryForList(sql.toString(), args.toArray()).stream().map(this::documentView).toList();
    } catch (BadSqlGrammarException legacySchema) {
      StringBuilder sql = new StringBuilder("select id,title,source_type,file_url,content,status,chunk_count,created_at from knowledge_document where 1=1");
      List<Object> args = new ArrayList<>();
      if (title != null && !title.isBlank()) {
        sql.append(" and title like ?");
        args.add("%" + title.trim() + "%");
      }
      if (sourceType != null && !sourceType.isBlank()) {
        sql.append(" and source_type=?");
        args.add(sourceType.trim());
      }
      if (status != null && !status.isBlank()) {
        sql.append(" and status=?");
        args.add(status.equals("true") || status.equals("1") ? "启用" : "停用");
      }
      sql.append(" order by id asc");
      return jdbc.queryForList(sql.toString(), args.toArray()).stream().map(this::documentView).toList();
    }
  }

  public Map<String, Object> get(long id) {
    try {
      List<Map<String, Object>> rows = jdbc.queryForList("select d.id,d.product_id,d.product_no,d.product_name,d.cover_url,d.title,d.knowledge_type,d.source_type,d.status,d.sort_order,d.updated_at,d.file_name,d.source_url,d.file_url,d.content from knowledge_document d where d.id=?", id);
      if (rows.isEmpty()) throw new IllegalArgumentException("知识资料不存在");
      return documentView(rows.get(0));
    } catch (BadSqlGrammarException legacySchema) {
      List<Map<String, Object>> rows = jdbc.queryForList("select id,title,source_type,file_url,content,status,chunk_count,created_at from knowledge_document where id=?", id);
      if (rows.isEmpty()) throw new IllegalArgumentException("知识资料不存在");
      return documentView(rows.get(0));
    }
  }

  @Transactional
  public Map<String, Object> save(Long id, Map<String, Object> request) {
    String title = required(request, "title");
    String sourceType = value(request, "sourceType", "用户上传");
    String knowledgeType = value(request, "knowledgeType", "卖点说明");
    String content = value(request, "content", "");
    if (content.isBlank()) throw new IllegalArgumentException("资料正文不能为空");
    String status = booleanValue(request.getOrDefault("status", true)) ? "启用" : "停用";
    int sortOrder = integer(request.get("sortOrder"), id == null ? nextSortOrder() : (int) id.longValue());
    try {
      if (id == null) {
        jdbc.update("insert into knowledge_document(product_id,product_no,product_name,cover_url,title,knowledge_type,source_type,status,sort_order,file_name,source_url,file_url,content,chunk_count,library_scope) values(?,?,?,?,?,?,?,?,?,?,?,?,?,?, '商品知识库')",
            nullableLong(request.get("productId")), value(request, "productNo", ""), value(request, "productName", "未关联商品"), value(request, "coverUrl", ""), title, knowledgeType, sourceType, status, sortOrder, value(request, "fileName", ""), value(request, "sourceUrl", ""), value(request, "sourceUrl", ""), content);
        id = jdbc.queryForObject("select last_insert_id()", Long.class);
      } else {
        int updated = jdbc.update("update knowledge_document set product_id=?,product_no=?,product_name=?,cover_url=?,title=?,knowledge_type=?,source_type=?,status=?,sort_order=?,file_name=?,source_url=?,file_url=?,content=?,library_scope='商品知识库' where id=?",
            nullableLong(request.get("productId")), value(request, "productNo", ""), value(request, "productName", "未关联商品"), value(request, "coverUrl", ""), title, knowledgeType, sourceType, status, sortOrder, value(request, "fileName", ""), value(request, "sourceUrl", ""), value(request, "sourceUrl", ""), content, id);
        if (updated == 0) throw new IllegalArgumentException("知识资料不存在");
      }
    } catch (BadSqlGrammarException legacySchema) {
      if (id == null) {
        jdbc.update("insert into knowledge_document(title,source_type,file_url,content,status) values(?,?,?,?,?)", title, sourceType, value(request, "sourceUrl", ""), content, status);
        id = jdbc.queryForObject("select last_insert_id()", Long.class);
      } else {
        int updated = jdbc.update("update knowledge_document set title=?,source_type=?,file_url=?,content=?,status=? where id=?", title, sourceType, value(request, "sourceUrl", ""), content, status, id);
        if (updated == 0) throw new IllegalArgumentException("知识资料不存在");
      }
    }
    if (id == null) throw new IllegalStateException("知识资料保存后无法读取记录");
    return get(id);
  }

  @Transactional
  public void remove(long id) {
    jdbc.update("delete from knowledge_chunk where document_id=?", id);
    if (jdbc.update("delete from knowledge_document where id=?", id) == 0) throw new IllegalArgumentException("知识资料不存在");
  }

  /**
   * Generate one consolidated searchable material from a product detail
   * record. The import is idempotent by product + material title, so an
   * operator can safely retry a selected-product or all-products import.
   */
  @Transactional
  public Map<String, Object> importProductDetails(Map<String, Object> request) {
    Map<String, Object> body = request == null ? Map.of() : request;
    boolean all = booleanValue(body.get("all")) || "all".equalsIgnoreCase(value(body, "mode", ""));
    Set<Long> selectedIds = longSet(body.get("productIds"));
    Long oneProductId = nullableLong(body.get("productId"));
    if (oneProductId != null) selectedIds.add(oneProductId);

    List<Map<String, Object>> products = loadImportProducts();
    if (!all) {
      products = products.stream()
          .filter(product -> selectedIds.contains(number(productValue(product, "id"), 0)))
          .toList();
    }
    if (products.isEmpty()) {
      throw new IllegalArgumentException(all ? "当前没有可导入的商品" : "请选择要导入的商品");
    }

    List<Map<String, Object>> imported = new ArrayList<>();
    int skipped = 0;
    for (Map<String, Object> product : products) {
      Map<String, Object> material = productMaterialPayload(product);
      if (documentExists(nullableLong(material.get("productId")), value(material, "title", ""))) {
        skipped++;
        continue;
      }
      imported.add(save(null, material));
    }
    Map<String, Object> result = new LinkedHashMap<>();
    result.put("products", products.size());
    result.put("importedCount", imported.size());
    result.put("skippedCount", skipped);
    result.put("documents", imported);
    return result;
  }

  private List<Map<String, Object>> loadImportProducts() {
    try {
      return jdbc.queryForList("select id,product_no,name,brand,category,cover_url,specs,description,selling_points,package_info,after_sale,ai_summary,sort_order from product where coalesce(status,1)=1 and coalesce(deleted,0)=0 order by sort_order asc,id asc");
    } catch (BadSqlGrammarException legacySchema) {
      return jdbc.queryForList("select id,name,brand,category,cover_url,specs,description from product order by id asc");
    }
  }

  private Map<String, Object> productMaterialPayload(Map<String, Object> product) {
    long productId = number(productValue(product, "id"), 0);
    String productNo = Objects.toString(productValue(product, "product_no"), "SP" + String.format("%010d", productId));
    String productName = Objects.toString(productValue(product, "name"), "未命名商品");
    String brand = Objects.toString(productValue(product, "brand"), "");
    String category = Objects.toString(productValue(product, "category"), "");
    String specs = text(productValue(product, "specs"), "核心参数以商品详情页为准。");
    String description = text(productValue(product, "description"), productName + "，" + specs + "，适合日常使用。");
    String sellingPoints = text(productValue(product, "selling_points"), specs);
    String packageInfo = text(productValue(product, "package_info"), "主机、说明书、电源适配器、保修卡，具体以实际发货清单为准。");
    String afterSale = text(productValue(product, "after_sale"), "支持 7 天无理由退换；质量问题按品牌官方政策享受保修服务。");
    String aiSummary = text(productValue(product, "ai_summary"), sellingPoints + "，适合" + (category.isBlank() ? "日常" : category) + "场景，库存充足。");
    int sort = Math.max(1, integer(productValue(product, "sort_order"), 0) * 10);
    String coverUrl = Objects.toString(productValue(product, "cover_url"), "");

    Map<String, Object> base = new LinkedHashMap<>();
    base.put("productId", productId);
    base.put("productNo", productNo);
    base.put("productName", productName);
    base.put("coverUrl", coverUrl);
    base.put("sourceType", "商品详情");
    base.put("status", true);

    return material(base, "商品综合资料", productName + " 商品知识", "product-" + productId + "-knowledge.md", sort,
        "商品名称：" + productName + "\n商品编号：" + productNo + "\n品牌：" + brand + "\n商品类别：" + category
            + "\n\n【商品介绍】\n" + description + "\n\n【核心卖点】\n" + sellingPoints
            + "\n\n【规格参数】\n" + specs + "\n\n【包装清单】\n" + packageInfo
            + "\n\n【售后说明】\n" + afterSale + "\n\n【导购摘要】\n" + aiSummary
            + "\n\n【资料状态】\n当前为商城商品目录整理的基础资料，待补充品牌官方或商家提供的真实文件后复核更新。");
  }

  private Map<String, Object> material(Map<String, Object> base, String knowledgeType, String title, String fileName, int sortOrder, String content) {
    Map<String, Object> material = new LinkedHashMap<>(base);
    material.put("knowledgeType", knowledgeType);
    material.put("title", title);
    material.put("fileName", fileName);
    material.put("sortOrder", sortOrder);
    material.put("content", content);
    material.put("sourceUrl", "");
    return material;
  }

  private boolean documentExists(Long productId, String title) {
    if (productId == null || title == null || title.isBlank()) return false;
    try {
      return !jdbc.queryForList("select id from knowledge_document where product_id=? and title=? limit 1", productId, title).isEmpty();
    } catch (BadSqlGrammarException legacySchema) {
      return false;
    }
  }

  private Set<Long> longSet(Object value) {
    Set<Long> values = new LinkedHashSet<>();
    if (value instanceof Iterable<?> iterable) {
      for (Object item : iterable) {
        Long id = nullableLong(item);
        if (id != null) values.add(id);
      }
    } else if (value != null) {
      for (String item : String.valueOf(value).split(",")) {
        Long id = nullableLong(item.trim());
        if (id != null) values.add(id);
      }
    }
    return values;
  }

  private Object productValue(Map<String, Object> product, String key) {
    Object value = product.get(key);
    if (value != null) return value;
    if (key.indexOf('_') >= 0) {
      StringBuilder camelBuilder = new StringBuilder();
      boolean upper = false;
      for (char character : key.toCharArray()) {
        if (character == '_') { upper = true; continue; }
        camelBuilder.append(upper ? Character.toUpperCase(character) : character);
        upper = false;
      }
      String camel = camelBuilder.toString();
      return product.get(camel);
    }
    return null;
  }

  private String text(Object value, String fallback) {
    String text = Objects.toString(value, "").trim();
    return text.isBlank() ? fallback : text;
  }

  public List<Map<String, Object>> chunks(String productName, String materialTitle, String chunkTitle, String vectorStatus) {
    return chunks(productName, materialTitle, chunkTitle, vectorStatus, null);
  }

  public List<Map<String, Object>> chunks(String productName, String materialTitle, String chunkTitle, String vectorStatus, String knowledgeType) {
    try {
      StringBuilder sql = new StringBuilder("select c.id,c.document_id,c.chunk_no,d.product_name,d.title as material_title,c.chunk_title,d.knowledge_type,c.content,c.token_count,c.embedding_model,c.vector_status,c.updated_at from knowledge_chunk c join knowledge_document d on d.id=c.document_id where 1=1");
      List<Object> args = new ArrayList<>();
      if (productName != null && !productName.isBlank()) { sql.append(" and d.product_name like ?"); args.add("%" + productName.trim() + "%"); }
      if (materialTitle != null && !materialTitle.isBlank()) { sql.append(" and d.title like ?"); args.add("%" + materialTitle.trim() + "%"); }
      if (chunkTitle != null && !chunkTitle.isBlank()) { sql.append(" and c.chunk_title like ?"); args.add("%" + chunkTitle.trim() + "%"); }
      if (vectorStatus != null && !vectorStatus.isBlank()) { sql.append(" and c.vector_status=?"); args.add(vectorStatus.trim()); }
      if (knowledgeType != null && !knowledgeType.isBlank()) { sql.append(" and d.knowledge_type=?"); args.add(knowledgeType.trim()); }
      sql.append(" order by c.id asc");
      return jdbc.queryForList(sql.toString(), args.toArray()).stream().map(this::chunkView).toList();
    } catch (BadSqlGrammarException legacySchema) {
      return jdbc.queryForList("select c.id,c.document_id,d.title as material_title,c.chunk_no,c.content,c.vector_id from knowledge_chunk c join knowledge_document d on d.id=c.document_id order by c.id asc").stream().map(row -> {
        Map<String, Object> view = chunkView(row);
        view.put("productName", "未关联商品");
        view.put("chunkTitle", "切片 " + Objects.toString(row.get("chunk_no"), ""));
        view.put("knowledgeType", "卖点说明");
        view.put("vectorStatus", Objects.toString(row.get("vector_id"), "").isBlank() ? "待生成" : "可用");
        view.put("embeddingModel", "text-embedding-v4");
        view.put("tokenCount", Objects.toString(row.get("content"), "").length());
        view.put("updatedAt", "");
        return view;
      }).toList();
    }
  }

  @Transactional
  public void removeChunk(long id) {
    if (jdbc.update("delete from knowledge_chunk where id=?", id) == 0) {
      throw new IllegalArgumentException("知识切片不存在");
    }
  }

  /** Removes generated chunks only; the source product knowledge documents remain intact. */
  @Transactional
  public Map<String, Object> removeAllProductChunks() {
    int deleted = jdbc.update("delete c from knowledge_chunk c join knowledge_document d on d.id=c.document_id where d.library_scope='商品知识库'");
    return Map.of("deleted", deleted);
  }

  /** The single administrator-managed rule used by every subsequent rebuild. */
  public Map<String, Object> chunkingRule() {
    try {
      Map<String, Object> row = jdbc.queryForMap("select max_chars,overlap_chars,min_chars,prefer_paragraph,updated_at from rag_chunking_rule where id=1");
      return ruleView(row);
    } catch (Exception ignored) {
      return Map.of("maxChars", 400, "overlapChars", 60, "minChars", 100, "preferParagraph", true, "updatedAt", "");
    }
  }

  @Transactional
  public Map<String, Object> saveChunkingRule(Map<String, Object> request) {
    int maxChars = integer(request.get("maxChars"), 400);
    int overlapChars = integer(request.get("overlapChars"), 60);
    int minChars = integer(request.get("minChars"), 100);
    boolean preferParagraph = booleanValue(request.getOrDefault("preferParagraph", true));
    if (maxChars < 100 || maxChars > 2000) throw new IllegalArgumentException("单片最大长度必须在 100 到 2000 字符之间");
    if (overlapChars < 0 || overlapChars >= maxChars) throw new IllegalArgumentException("重叠长度必须大于等于 0 且小于单片最大长度");
    if (minChars < 20 || minChars > maxChars) throw new IllegalArgumentException("最小片段长度必须在 20 到单片最大长度之间");
    jdbc.update("insert into rag_chunking_rule(id,max_chars,overlap_chars,min_chars,prefer_paragraph) values(1,?,?,?,?) on duplicate key update max_chars=values(max_chars),overlap_chars=values(overlap_chars),min_chars=values(min_chars),prefer_paragraph=values(prefer_paragraph)",
        maxChars, overlapChars, minChars, preferParagraph);
    return chunkingRule();
  }

  public Map<String, Object> rebuildChunks() {
    synchronized (chunkingLock) {
      if ("RUNNING".equals(chunkingJob.status)) return chunkingJob.view();
      List<Map<String, Object>> documents = list(null, null, null, null, null);
      ModelConfigService.ActiveChatConfig config = modelConfigs.activeChatConfig().orElse(null);
      if (config == null) {
        chunkingJob = ChunkingJob.failed("未配置可用的对话模型。请在“AI 模型配置”中启用并填写对话模型 API Key");
        return chunkingJob.view();
      }
      if (documents.isEmpty()) {
        chunkingJob = ChunkingJob.finished("没有可切分的商品知识资料", 0, config.modelName());
        return chunkingJob.view();
      }
      ChunkingJob job = new ChunkingJob(UUID.randomUUID().toString(), documents.size(), config.modelName(), "模型切片任务已提交，正在准备资料");
      chunkingJob = job;
      Map<String, Object> rule = chunkingRule();
      CompletableFuture.runAsync(() -> executeChunkingJob(job, documents, rule, config));
      return job.view();
    }
  }

  private void executeChunkingJob(ChunkingJob job, List<Map<String, Object>> documents,
      Map<String, Object> rule, ModelConfigService.ActiveChatConfig config) {
    try {
      // A full rebuild replaces any previous generated chunks. Completed
      // documents are then written one by one, so a later model failure does
      // not make the progress indicator claim that invisible data exists.
      clearChunksForRebuild(documents);
      int count = splitDocumentsWithModel(documents, rule, config, job);
      job.generatedChunks = count;
      job.completed = documents.size();
      if (job.failedDocuments.isEmpty()) {
        job.status = "SUCCESS";
        job.message = "模型语义切片完成，共生成 " + count + " 条切片";
      } else {
        job.status = "PARTIAL_SUCCESS";
        job.message = "模型切片已完成：成功 " + (documents.size() - job.failedDocuments.size()) + "/" + documents.size()
            + " 份资料，" + job.failedDocuments.size() + " 份失败；成功切片已入库";
      }
      job.finishedAt = LocalDateTime.now();
    } catch (Exception ex) {
      job.status = "FAILED";
      job.message = "模型切片失败：" + safeMessage(ex);
      job.finishedAt = LocalDateTime.now();
    }
  }

  private int persistChunks(List<Map<String, Object>> documents, Map<Long, List<String>> piecesByDocument) {
    int count = 0;
    for (Map<String, Object> document : documents) {
      long documentId = number(document.get("id"), 0);
      List<String> pieces = piecesByDocument.getOrDefault(documentId, List.of());
      jdbc.update("delete from knowledge_chunk where document_id=?", documentId);
      for (int i = 0; i < pieces.size(); i++) {
        String piece = pieces.get(i);
        try {
          jdbc.update("insert into knowledge_chunk(document_id,chunk_no,chunk_title,content,token_count,embedding_model,vector_status,metadata_json) values(?,?,?,?,?,?,?,JSON_OBJECT('productNo',?,'sourceType',?))",
              documentId, i + 1, Objects.toString(document.get("title"), "") + " · 切片" + (i + 1), piece, piece.length(), "text-embedding-v4", "待生成", Objects.toString(document.get("productNo"), ""), Objects.toString(document.get("sourceType"), ""));
        } catch (BadSqlGrammarException legacySchema) {
          jdbc.update("insert into knowledge_chunk(document_id,chunk_no,content,metadata_json) values(?,?,?,JSON_OBJECT('sourceType',?))", documentId, i + 1, piece, Objects.toString(document.get("sourceType"), ""));
        }
        count++;
      }
      try { jdbc.update("update knowledge_document set chunk_count=? where id=?", pieces.size(), documentId); } catch (BadSqlGrammarException ignored) { }
    }
    return count;
  }

  private void clearChunksForRebuild(List<Map<String, Object>> documents) {
    for (Map<String, Object> document : documents) {
      long documentId = number(document.get("id"), 0);
      jdbc.update("delete from knowledge_chunk where document_id=?", documentId);
      try { jdbc.update("update knowledge_document set chunk_count=0 where id=?", documentId); }
      catch (BadSqlGrammarException ignored) { }
    }
  }

  public Map<String, Object> rebuildEmbeddings() {
    synchronized (embeddingLock) {
      if ("RUNNING".equals(embeddingJob.status)) return embeddingJob.view();
      List<Map<String, Object>> chunks;
      try {
        chunks = jdbc.queryForList("select id,content from knowledge_chunk where content is not null and content<>'' order by id");
      } catch (Exception ex) {
        embeddingJob = EmbeddingJob.failed("无法读取知识切片：" + safeMessage(ex));
        return embeddingJob.view();
      }

      if (chunks.isEmpty()) {
        EmbeddingJob job = new EmbeddingJob(UUID.randomUUID().toString(), 0, "SUCCESS", "没有待向量化的知识切片");
        job.finishedAt = LocalDateTime.now();
        embeddingJob = job;
        return job.view();
      }
      var config = modelConfigs.activeEmbeddingConfig();
      if (config.isEmpty()) {
        embeddingJob = EmbeddingJob.failed("未配置可用的百炼 Embedding 模型。请在“AI 模型配置”中填写并启用 BAILIAN / text-embedding-v4 的 API Key");
        return embeddingJob.view();
      }
      if (!"BAILIAN".equalsIgnoreCase(config.get().provider())) {
        embeddingJob = EmbeddingJob.failed("当前 Embedding 配置不是百炼模型，暂不支持");
        return embeddingJob.view();
      }

      EmbeddingJob job = new EmbeddingJob(UUID.randomUUID().toString(), chunks.size(), "RUNNING", "正在调用百炼 text-embedding-v4 生成真实向量");
      embeddingJob = job;
      jdbc.update("update knowledge_chunk set vector_status='生成中' where content is not null and content<>''");
      CompletableFuture.runAsync(() -> executeEmbeddingJob(job, chunks, config.get()));
      return job.view();
    }
  }

  /** Calls the provider in its documented ten-text batch size and stores the returned float vectors. */
  private void executeEmbeddingJob(EmbeddingJob job, List<Map<String, Object>> chunks,
      ModelConfigService.ActiveEmbeddingConfig config) {
    try {
      for (int start = 0; start < chunks.size(); start += 10) {
        List<Map<String, Object>> batch = chunks.subList(start, Math.min(start + 10, chunks.size()));
        List<String> inputs = batch.stream().map(row -> Objects.toString(row.get("content"), "")).toList();
        List<List<Double>> vectors = requestEmbeddings(config, inputs);
        if (vectors.size() != batch.size()) throw new IllegalStateException("向量服务返回数量与请求不一致");
        for (int index = 0; index < batch.size(); index++) {
          long id = number(batch.get(index).get("id"), 0);
          List<Double> vector = vectors.get(index);
          jdbc.update("update knowledge_chunk set vector_id=?,vector_json=?,embedding_dimension=?,vector_status='可用',embedding_model=?,updated_at=now() where id=?",
              "bailian-" + id, json.writeValueAsString(vector), vector.size(), config.modelName(), id);
          job.completed++;
        }
      }
      job.status = "SUCCESS";
      job.message = "真实向量生成完成";
      job.finishedAt = LocalDateTime.now();
    } catch (Exception ex) {
      jdbc.update("update knowledge_chunk set vector_status='失败' where vector_status='生成中'");
      job.status = "FAILED";
      job.message = "向量生成失败：" + safeMessage(ex);
      job.finishedAt = LocalDateTime.now();
    }
  }

  private List<List<Double>> requestEmbeddings(ModelConfigService.ActiveEmbeddingConfig config,
      List<String> inputs) throws Exception {
    String endpoint = config.endpoint().replaceAll("/+$", "");
    Map<String, Object> payload = new LinkedHashMap<>();
    payload.put("model", config.modelName());
    payload.put("input", inputs);
    payload.put("dimensions", 1024);
    payload.put("encoding_format", "float");
    HttpRequest request = HttpRequest.newBuilder(URI.create(endpoint + "/embeddings"))
        .timeout(Duration.ofSeconds(45))
        .header("Authorization", "Bearer " + config.apiKey())
        .header("Content-Type", "application/json")
        .POST(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(payload), StandardCharsets.UTF_8))
        .build();
    HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
    if (response.statusCode() < 200 || response.statusCode() >= 300) {
      JsonNode error = json.readTree(response.body()).path("error");
      throw new IllegalStateException("百炼接口返回 HTTP " + response.statusCode() + "：" + error.path("message").asText("请求失败"));
    }
    JsonNode data = json.readTree(response.body()).path("data");
    if (!data.isArray()) throw new IllegalStateException("百炼接口未返回向量数据");
    List<List<Double>> vectors = new ArrayList<>();
    for (JsonNode item : data) {
      JsonNode embedding = item.path("embedding");
      if (!embedding.isArray() || embedding.isEmpty()) throw new IllegalStateException("百炼接口返回了空向量");
      List<Double> vector = new ArrayList<>();
      for (JsonNode number : embedding) vector.add(number.asDouble());
      vectors.add(vector);
    }
    return vectors;
  }

  private String safeMessage(Exception ex) {
    String message = ex.getMessage();
    return message == null || message.isBlank() ? ex.getClass().getSimpleName() : message;
  }

  /**
   * Returns the latest in-process vectorization task. The task deliberately
   * lives outside the HTTP request so the browser can be closed while the
   * embedding worker continues to process the remaining chunks.
   */
  public Map<String, Object> embeddingProgress(String taskId) {
    EmbeddingJob current = embeddingJob;
    if (taskId != null && !taskId.isBlank() && !taskId.equals(current.taskId)) {
      Map<String, Object> idle = EmbeddingJob.idle().view();
      idle.put("taskId", taskId);
      idle.put("status", "NOT_FOUND");
      idle.put("message", "向量化任务不存在或已重启");
      return idle;
    }
    return current.view();
  }

  /** Returns the latest asynchronous semantic chunking task for the admin UI. */
  public Map<String, Object> chunkingProgress(String taskId) {
    ChunkingJob current = chunkingJob;
    if (taskId != null && !taskId.isBlank() && !taskId.equals(current.taskId)) {
      Map<String, Object> idle = ChunkingJob.idle().view();
      idle.put("taskId", taskId);
      idle.put("status", "NOT_FOUND");
      idle.put("message", "模型切片任务不存在或服务已重启");
      return idle;
    }
    return current.view();
  }

  private static final class ChunkingJob {
    private final String taskId;
    private final int total;
    private final String model;
    private volatile int completed;
    private volatile int generatedChunks;
    private volatile String status;
    private volatile String message;
    private final List<Map<String, Object>> failedDocuments = java.util.Collections.synchronizedList(new ArrayList<>());
    private final LocalDateTime startedAt;
    private volatile LocalDateTime finishedAt;

    private ChunkingJob(String taskId, int total, String model, String message) {
      this.taskId = taskId;
      this.total = Math.max(0, total);
      this.model = model;
      this.status = "RUNNING";
      this.message = message;
      this.startedAt = LocalDateTime.now();
    }

    private static ChunkingJob idle() {
      ChunkingJob job = new ChunkingJob("", 0, "", "尚未开始模型切片");
      job.status = "IDLE";
      return job;
    }

    private static ChunkingJob failed(String message) {
      ChunkingJob job = new ChunkingJob("", 0, "", message);
      job.status = "FAILED";
      job.finishedAt = LocalDateTime.now();
      return job;
    }

    private static ChunkingJob finished(String message, int chunks, String model) {
      ChunkingJob job = new ChunkingJob(UUID.randomUUID().toString(), 0, model, message);
      job.generatedChunks = chunks;
      job.status = "SUCCESS";
      job.finishedAt = LocalDateTime.now();
      return job;
    }

    private Map<String, Object> view() {
      boolean completedStatus = "SUCCESS".equals(status) || "PARTIAL_SUCCESS".equals(status);
      int percent = total <= 0 ? (completedStatus ? 100 : 0)
          : completedStatus ? 100 : Math.min(95, completed * 95 / total);
      Map<String, Object> view = new LinkedHashMap<>();
      view.put("taskId", taskId);
      view.put("total", total);
      view.put("completed", completed);
      view.put("generatedChunks", generatedChunks);
      view.put("failedCount", failedDocuments.size());
      view.put("failedDocuments", List.copyOf(failedDocuments));
      view.put("percent", percent);
      view.put("status", status);
      view.put("message", message);
      view.put("model", model);
      view.put("startedAt", startedAt == null ? null : startedAt.toString());
      view.put("finishedAt", finishedAt == null ? null : finishedAt.toString());
      return view;
    }

    private void recordFailure(Map<String, Object> document, String message) {
      Map<String, Object> failure = new LinkedHashMap<>();
      failure.put("documentId", document.get("id"));
      failure.put("productName", Objects.toString(document.get("productName"), ""));
      failure.put("materialTitle", Objects.toString(document.get("title"), ""));
      failure.put("message", message);
      failedDocuments.add(failure);
    }
  }

  private static final class EmbeddingJob {
    private final String taskId;
    private final int total;
    private volatile int completed;
    private volatile String status;
    private volatile String message;
    private final LocalDateTime startedAt;
    private volatile LocalDateTime finishedAt;

    private EmbeddingJob(String taskId, int total, String status, String message) {
      this.taskId = taskId;
      this.total = Math.max(0, total);
      this.status = status;
      this.message = message;
      this.startedAt = LocalDateTime.now();
    }

    private static EmbeddingJob idle() {
      return new EmbeddingJob("", 0, "IDLE", "尚未开始向量化");
    }

    private static EmbeddingJob failed(String message) {
      EmbeddingJob job = new EmbeddingJob("", 0, "FAILED", message);
      job.finishedAt = LocalDateTime.now();
      return job;
    }

    private Map<String, Object> view() {
      int percent = total <= 0 ? ("SUCCESS".equals(status) ? 100 : 0) : Math.min(100, completed * 100 / total);
      Map<String, Object> view = new LinkedHashMap<>();
      view.put("taskId", taskId);
      view.put("total", total);
      view.put("completed", completed);
      view.put("percent", percent);
      view.put("status", status);
      view.put("message", message);
      view.put("startedAt", startedAt == null ? null : startedAt.toString());
      view.put("finishedAt", finishedAt == null ? null : finishedAt.toString());
      view.put("model", "text-embedding-v4");
      view.put("dimension", 1024);
      return view;
    }
  }

  public List<Map<String, Object>> search(String question, Long productId, int topK) {
    String query = Objects.toString(question, "").trim();
    if (query.isBlank()) return List.of();
    var config = modelConfigs.activeEmbeddingConfig()
        .orElseThrow(() -> new IllegalStateException("未配置可用的百炼 Embedding 模型，无法进行语义检索"));
    try {
      List<Double> queryVector = requestEmbeddings(config, List.of(query)).getFirst();
      String sql = "select c.id,c.document_id,c.chunk_no,d.product_id,d.product_name,d.title as material_title,"
          + "c.chunk_title,d.knowledge_type,c.content,c.token_count,c.embedding_model,c.vector_status,c.updated_at,c.vector_json "
          + "from knowledge_chunk c join knowledge_document d on d.id=c.document_id "
          + "where c.vector_status='可用' and c.vector_json is not null and c.vector_json<>''";
      List<Object> args = new ArrayList<>();
      if (productId != null) { sql += " and d.product_id=?"; args.add(productId); }
      return jdbc.queryForList(sql, args.toArray()).stream()
          .map(row -> {
            Map<String, Object> result = chunkView(row);
            result.put("similarity", cosine(queryVector, parseVector(Objects.toString(row.get("vector_json"), ""))));
            return result;
          })
          .filter(row -> Double.isFinite((Double) row.get("similarity")))
          .sorted(Comparator.comparingDouble(row -> -((Double) row.get("similarity"))))
          .limit(Math.max(1, Math.min(topK, 50)))
          .toList();
    } catch (Exception ex) {
      throw new IllegalStateException("语义检索失败：" + safeMessage(ex), ex);
    }
  }

  private List<Double> parseVector(String stored) {
    try {
      JsonNode values = json.readTree(stored);
      if (!values.isArray() || values.isEmpty()) return List.of();
      List<Double> vector = new ArrayList<>();
      for (JsonNode value : values) vector.add(value.asDouble());
      return vector;
    } catch (Exception ex) {
      return List.of();
    }
  }

  private double cosine(List<Double> left, List<Double> right) {
    if (left.isEmpty() || left.size() != right.size()) return Double.NaN;
    double dot = 0, leftNorm = 0, rightNorm = 0;
    for (int i = 0; i < left.size(); i++) {
      double a = left.get(i), b = right.get(i);
      dot += a * b; leftNorm += a * a; rightNorm += b * b;
    }
    return leftNorm == 0 || rightNorm == 0 ? Double.NaN : dot / Math.sqrt(leftNorm * rightNorm);
  }

  /**
   * Lets the administrator-configured chat model find meaningful boundaries. The
   * local rules are constraints for the model, not a character-based fallback.
   * Each successful document is immediately persisted so partial progress stays
   * visible if a later model response cannot be recovered.
   */
  private int splitDocumentsWithModel(List<Map<String, Object>> documents,
      Map<String, Object> rule, ModelConfigService.ActiveChatConfig config, ChunkingJob job) {
    int generatedChunks = 0;
    for (int start = 0; start < documents.size(); start += MODEL_CHUNK_BATCH_SIZE) {
      List<Map<String, Object>> batch = documents.subList(start, Math.min(start + MODEL_CHUNK_BATCH_SIZE, documents.size()));
      try {
        String prompt = buildChunkingPrompt(batch, rule);
        JsonNode root = parseModelJson(requestChunkingCompletion(config, prompt));
        Map<String, Object> document = batch.getFirst();
        long documentId = number(document.get("id"), 0);
        List<String> pieces = extractModelChunks(root);
        // MiniMax-M3 occasionally returns an equivalent JSON envelope such as
        // {"data":{"items":[...]}} instead of the requested {"chunks":[...]}.
        // Retry once with an even narrower contract before reporting a failure.
        if (pieces.isEmpty()) {
          root = parseModelJson(requestChunkingCompletion(config, buildChunkingRetryPrompt(batch, rule)));
          pieces = extractModelChunks(root);
        }
        // A delimiter-only contract is intentionally the final fallback: it is
        // still the model choosing semantic boundaries, but avoids losing a
        // whole 140-document job because one response ignores JSON field names.
        if (pieces.isEmpty()) {
          pieces = parseDelimitedChunks(requestChunkingCompletion(config, buildChunkingDelimiterPrompt(batch, rule)));
        }
        if (pieces.isEmpty()) throw new IllegalStateException("模型未返回可识别的切片内容：资料 " + documentId);
        generatedChunks += persistChunks(batch, Map.of(documentId, pieces));
        job.completed = Math.min(job.total, start + batch.size());
        job.generatedChunks = generatedChunks;
        job.message = "模型正在按语义切分商品资料：已完成 " + job.completed + "/" + job.total
            + "，已入库 " + job.generatedChunks + " 条切片";
      } catch (Exception ex) {
        Map<String, Object> document = batch.getFirst();
        job.recordFailure(document, safeMessage(ex));
        job.completed = Math.min(job.total, start + batch.size());
        job.generatedChunks = generatedChunks;
        job.message = "模型正在继续处理：已完成 " + job.completed + "/" + job.total
            + "，已入库 " + job.generatedChunks + " 条切片，失败 " + job.failedDocuments.size() + " 份";
      }
    }
    return generatedChunks;
  }

  private String requestChunkingCompletion(ModelConfigService.ActiveChatConfig config, String prompt) throws Exception {
    String endpoint = config.endpoint().replaceAll("/+$", "");
    String url = endpoint.endsWith("/chat/completions") ? endpoint : endpoint + "/chat/completions";
    Map<String, Object> payload = new LinkedHashMap<>();
    payload.put("model", config.modelName());
    payload.put("messages", List.of(
        Map.of("role", "system", "content", "你是严谨的中文 RAG 知识切片助手。必须完整保留原文事实，只能按语义边界切分，且只能输出合法 JSON。"),
        Map.of("role", "user", "content", prompt)));
    payload.put("temperature", 0.1);
    payload.put("max_tokens", Math.min(config.maxOutputTokens() == null ? 2048 : config.maxOutputTokens(), 2048));
    HttpRequest request = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(60))
        .header("Authorization", "Bearer " + config.apiKey())
        .header("Content-Type", MediaType.APPLICATION_JSON_VALUE)
        .POST(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(payload)))
        .build();
    HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
    if (response.statusCode() < 200 || response.statusCode() >= 300) {
      throw new IllegalStateException("模型服务返回 HTTP " + response.statusCode());
    }
    String content = json.readTree(response.body()).at("/choices/0/message/content").asText("").trim();
    if (content.isBlank()) throw new IllegalStateException("模型未返回切片内容");
    return content;
  }

  private String buildChunkingPrompt(List<Map<String, Object>> documents, Map<String, Object> rule) throws Exception {
    String source = Objects.toString(documents.getFirst().get("content"), "").trim();
    return "请对下面这一份商品知识资料做语义切片。规则：每个切片不得超过 " + integer(rule.get("maxChars"), 400)
        + " 个字符；相邻切片可保留约 " + integer(rule.get("overlapChars"), 60) + " 个字符的必要上下文；避免少于 "
        + integer(rule.get("minChars"), 100) + " 字符的孤立片段；"
        + (booleanValue(rule.getOrDefault("preferParagraph", true)) ? "优先保留完整段落。" : "以语义完整为先。")
        + "资料较短且语义完整时只返回一个切片。不要概括、补充、改写或丢失原文事实。"
        + "只返回 JSON，不要 Markdown、说明文字或 documentId：{\"chunks\":[\"原文片段1\",\"原文片段2\"]}。\n资料正文：\n"
        + source;
  }

  private String buildChunkingRetryPrompt(List<Map<String, Object>> documents, Map<String, Object> rule) throws Exception {
    return "上一轮输出的字段格式不正确。请重新完成同一件事，并严格只输出下面唯一 JSON 对象，字段名必须是英文 chunks，值必须是字符串数组："
        + "{\"chunks\":[\"原文片段1\",\"原文片段2\"]}。不得输出 data、documents、items、解释或 Markdown。\n"
        + buildChunkingPrompt(documents, rule);
  }

  private String buildChunkingDelimiterPrompt(List<Map<String, Object>> documents, Map<String, Object> rule) {
    String source = Objects.toString(documents.getFirst().get("content"), "").trim();
    return "请对下面商品资料按语义边界切片。每片最多 " + integer(rule.get("maxChars"), 400)
        + " 个字符，避免少于 " + integer(rule.get("minChars"), 100) + " 字符；不得概括、改写、补充或遗漏原文。"
        + "只输出原文切片；不同切片之间必须且只能用单独一行 <<<CHUNK>>> 分隔，不要 JSON、标题、Markdown 或解释。"
        + "资料较短且语义完整时只输出一个切片。\n资料正文：\n" + source;
  }

  private List<String> extractModelChunks(JsonNode root) {
    List<String> pieces = new ArrayList<>();
    collectChunkTexts(root, pieces, 0);
    return pieces.stream().map(String::trim).filter(piece -> !piece.isBlank()).toList();
  }

  private void collectChunkTexts(JsonNode node, List<String> pieces, int depth) {
    if (node == null || node.isMissingNode() || node.isNull() || depth > 5) return;
    if (node.isArray()) {
      for (JsonNode item : node) {
        if (item.isTextual()) pieces.add(item.asText());
        else if (item.isObject()) {
          JsonNode text = firstText(item, "content", "text", "chunk", "segment", "value");
          if (text != null) pieces.add(text.asText());
          else collectChunkTexts(item, pieces, depth + 1);
        }
      }
      return;
    }
    if (!node.isObject()) return;
    for (String key : List.of("chunks", "segments", "slices", "items", "data", "result", "documents")) {
      JsonNode candidate = node.get(key);
      if (candidate != null) collectChunkTexts(candidate, pieces, depth + 1);
    }
  }

  private JsonNode firstText(JsonNode object, String... names) {
    for (String name : names) {
      JsonNode value = object.get(name);
      if (value != null && value.isTextual() && !value.asText().isBlank()) return value;
    }
    return null;
  }

  private List<String> parseDelimitedChunks(String response) {
    String value = response.trim().replaceFirst("(?s)^\\s*<think>.*?</think>\\s*", "");
    List<String> pieces = new ArrayList<>();
    for (String piece : value.split("(?m)^\\s*<<<CHUNK>>>\\s*$")) {
      String cleaned = piece.trim();
      if (!cleaned.isBlank()) pieces.add(cleaned);
    }
    return pieces;
  }

  private JsonNode parseModelJson(String content) throws Exception {
    String value = content.trim();
    // MiniMax's OpenAI-compatible text models prepend their visible reasoning
    // in a <think> block. It is not part of the JSON result requested here.
    value = value.replaceFirst("(?s)^\\s*<think>.*?</think>\\s*", "");
    if (value.startsWith("```")) {
      value = value.replaceFirst("^```(?:json)?\\s*", "").replaceFirst("\\s*```$", "").trim();
    }
    if (!value.startsWith("[")) {
      int objectStart = value.indexOf('{');
      int objectEnd = value.lastIndexOf('}');
      if (objectStart >= 0 && objectEnd > objectStart) value = value.substring(objectStart, objectEnd + 1);
    }
    return json.readTree(value);
  }

  private Map<String, Object> ruleView(Map<String, Object> row) {
    Map<String, Object> view = new LinkedHashMap<>();
    view.put("maxChars", integer(row.get("max_chars"), 400));
    view.put("overlapChars", integer(row.get("overlap_chars"), 60));
    view.put("minChars", integer(row.get("min_chars"), 100));
    view.put("preferParagraph", booleanValue(row.get("prefer_paragraph")));
    view.put("updatedAt", Objects.toString(row.get("updated_at"), ""));
    return view;
  }

  private void appendDocumentFilters(StringBuilder sql, List<Object> args, String productName, String title, String knowledgeType, String sourceType, String status) {
    if (productName != null && !productName.isBlank()) { sql.append(" and (d.product_name like ? or d.product_no like ?)"); args.add("%" + productName.trim() + "%"); args.add("%" + productName.trim() + "%"); }
    if (title != null && !title.isBlank()) { sql.append(" and (d.title like ? or coalesce(d.file_name,'') like ?)"); args.add("%" + title.trim() + "%"); args.add("%" + title.trim() + "%"); }
    if (knowledgeType != null && !knowledgeType.isBlank()) { sql.append(" and d.knowledge_type=?"); args.add(knowledgeType.trim()); }
    if (sourceType != null && !sourceType.isBlank()) { sql.append(" and d.source_type=?"); args.add(sourceType.trim()); }
    if (status != null && !status.isBlank()) { sql.append(" and d.status=?"); args.add(status.equals("true") || status.equals("1") ? "启用" : "停用"); }
  }

  private Map<String, Object> documentView(Map<String, Object> row) {
    Map<String, Object> view = new LinkedHashMap<>();
    long id = number(row.get("id"), 0);
    view.put("id", id);
    view.put("productId", row.get("product_id"));
    view.put("productNo", Objects.toString(row.get("product_no"), ""));
    view.put("productName", Objects.toString(row.get("product_name"), "未关联商品"));
    view.put("title", row.get("title"));
    view.put("knowledgeType", Objects.toString(row.get("knowledge_type"), "卖点说明"));
    view.put("sourceType", Objects.toString(row.get("source_type"), "用户上传"));
    view.put("status", booleanValue(row.get("status")));
    view.put("sortOrder", integer(row.get("sort_order"), (int) id));
    view.put("updatedAt", Objects.toString(row.get("updated_at"), Objects.toString(row.get("created_at"), "")));
    view.put("fileName", Objects.toString(row.get("file_name"), ""));
    view.put("sourceUrl", Objects.toString(row.get("source_url"), Objects.toString(row.get("file_url"), "")));
    view.put("fileUrl", Objects.toString(row.get("file_url"), ""));
    view.put("content", Objects.toString(row.get("content"), ""));
    view.put("chunkCount", integer(row.get("chunk_count"), 0));
    view.put("coverUrl", Objects.toString(row.get("cover_url"), ""));
    return view;
  }

  private Map<String, Object> chunkView(Map<String, Object> row) {
    Map<String, Object> view = new LinkedHashMap<>();
    String content = Objects.toString(row.get("content"), "");
    view.put("id", row.get("id")); view.put("documentId", row.get("document_id")); view.put("chunkNo", row.get("chunk_no")); view.put("productName", row.get("product_name"));
    view.put("materialTitle", row.get("material_title")); view.put("chunkTitle", row.get("chunk_title")); view.put("knowledgeType", row.get("knowledge_type"));
    view.put("content", content); view.put("charCount", content.length()); view.put("tokenCount", row.get("token_count")); view.put("embeddingModel", row.get("embedding_model"));
    view.put("vectorStatus", row.get("vector_status")); view.put("updatedAt", row.get("updated_at"));
    return view;
  }

  private int nextSortOrder() {
    try {
      Number value = jdbc.queryForObject("select coalesce(max(sort_order),0)+1 from knowledge_document", Number.class);
      return value == null ? 1 : value.intValue();
    } catch (BadSqlGrammarException ignored) {
      Number value = jdbc.queryForObject("select count(*)+1 from knowledge_document", Number.class);
      return value == null ? 1 : value.intValue();
    }
  }
  private String required(Map<String, Object> request, String key) { String value = value(request, key, ""); if (value.isBlank()) throw new IllegalArgumentException(key + " 不能为空"); return value; }
  private String value(Map<String, Object> request, String key, String fallback) { return Objects.toString(request == null ? null : request.get(key), fallback).trim(); }
  private boolean booleanValue(Object value) { if (value instanceof Boolean b) return b; return !(value == null || "0".equals(String.valueOf(value)) || "false".equalsIgnoreCase(String.valueOf(value)) || "停用".equals(String.valueOf(value))); }
  private int integer(Object value, int fallback) { try { return value == null ? fallback : Integer.parseInt(String.valueOf(value)); } catch (NumberFormatException ignored) { return fallback; } }
  private long number(Object value, long fallback) { try { return value == null ? fallback : Long.parseLong(String.valueOf(value)); } catch (NumberFormatException ignored) { return fallback; } }
  private Long nullableLong(Object value) { try { return value == null || String.valueOf(value).isBlank() ? null : Long.valueOf(String.valueOf(value)); } catch (NumberFormatException ignored) { return null; } }
}
