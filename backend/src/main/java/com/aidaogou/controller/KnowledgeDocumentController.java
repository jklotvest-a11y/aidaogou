package com.aidaogou.controller;

import com.aidaogou.dto.ApiResponse;
import com.aidaogou.service.KnowledgeDocumentService;
import java.util.Map;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Admin endpoints for the three RAG knowledge-base screens. */
@RestController
@RequestMapping("/api/admin")
public class KnowledgeDocumentController {
  private final KnowledgeDocumentService knowledge;

  public KnowledgeDocumentController(KnowledgeDocumentService knowledge) {
    this.knowledge = knowledge;
  }

  @GetMapping("/knowledge-documents")
  public ApiResponse<?> documents(@RequestParam(required = false) String productName,
      @RequestParam(required = false) String title,
      @RequestParam(required = false) String knowledgeType,
      @RequestParam(required = false) String sourceType,
      @RequestParam(required = false) String status) {
    return ApiResponse.ok(knowledge.list(productName, title, knowledgeType, sourceType, status));
  }

  @GetMapping("/knowledge-documents/{id}")
  public ApiResponse<?> document(@PathVariable long id) {
    return ApiResponse.ok(knowledge.get(id));
  }

  @PostMapping("/knowledge-documents")
  public ApiResponse<?> create(@RequestBody Map<String, Object> body) {
    return ApiResponse.ok(knowledge.save(null, body));
  }

  @PutMapping("/knowledge-documents/{id}")
  public ApiResponse<?> update(@PathVariable long id, @RequestBody Map<String, Object> body) {
    return ApiResponse.ok(knowledge.save(id, body));
  }

  @DeleteMapping("/knowledge-documents/{id}")
  public ApiResponse<?> delete(@PathVariable long id) {
    knowledge.remove(id);
    return ApiResponse.ok(Map.of("id", id, "deleted", true));
  }

  @PostMapping("/knowledge-documents/import-product-details")
  public ApiResponse<?> importProductDetails(@RequestBody Map<String, Object> body) {
    return ApiResponse.ok(knowledge.importProductDetails(body));
  }

  @GetMapping("/knowledge-chunks")
  public ApiResponse<?> chunks(@RequestParam(required = false) String productName,
      @RequestParam(required = false) String materialTitle,
      @RequestParam(required = false) String chunkTitle,
      @RequestParam(required = false) String vectorStatus,
      @RequestParam(required = false) String knowledgeType) {
    return ApiResponse.ok(knowledge.chunks(productName, materialTitle, chunkTitle, vectorStatus, knowledgeType));
  }

  @DeleteMapping("/knowledge-chunks/{id}")
  public ApiResponse<?> deleteChunk(@PathVariable long id) {
    knowledge.removeChunk(id);
    return ApiResponse.ok(Map.of("id", id, "deleted", true));
  }

  @DeleteMapping("/knowledge-chunks")
  public ApiResponse<?> deleteAllChunks() {
    return ApiResponse.ok(knowledge.removeAllProductChunks());
  }

  @PostMapping("/knowledge-chunks/rebuild")
  public ApiResponse<?> rebuildChunks() {
    return ApiResponse.ok(knowledge.rebuildChunks());
  }

  @GetMapping("/knowledge-chunks/progress")
  public ApiResponse<?> chunkingProgress(@RequestParam(required = false) String taskId) {
    return ApiResponse.ok(knowledge.chunkingProgress(taskId));
  }

  @GetMapping("/knowledge-chunks/rule")
  public ApiResponse<?> chunkingRule() {
    return ApiResponse.ok(knowledge.chunkingRule());
  }

  @PutMapping("/knowledge-chunks/rule")
  public ApiResponse<?> saveChunkingRule(@RequestBody Map<String, Object> body) {
    return ApiResponse.ok(knowledge.saveChunkingRule(body));
  }

  @PostMapping("/knowledge-chunks/embeddings/rebuild")
  public ApiResponse<?> rebuildEmbeddings() {
    return ApiResponse.ok(knowledge.rebuildEmbeddings());
  }

  @GetMapping("/knowledge-chunks/embeddings/progress")
  public ApiResponse<?> embeddingProgress(@RequestParam(required = false) String taskId) {
    return ApiResponse.ok(knowledge.embeddingProgress(taskId));
  }

  @PostMapping("/knowledge-chunks/search")
  public ApiResponse<?> search(@RequestBody Map<String, Object> body) {
    String question = String.valueOf(body.getOrDefault("question", ""));
    Long productId = null;
    try { if (body.get("productId") != null && !String.valueOf(body.get("productId")).isBlank()) productId = Long.valueOf(String.valueOf(body.get("productId"))); } catch (NumberFormatException ignored) { }
    int topK = 5;
    try { if (body.get("topK") != null) topK = Integer.parseInt(String.valueOf(body.get("topK"))); } catch (NumberFormatException ignored) { }
    return ApiResponse.ok(knowledge.search(question, productId, topK));
  }
}
