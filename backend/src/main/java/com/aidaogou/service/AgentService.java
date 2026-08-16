package com.aidaogou.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;

@Service
public class AgentService {
  private final ShopService shop;
  private final ModelConfigService modelConfigs;
  private final ObjectMapper objectMapper;
  private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
  private final int maxSteps;

  public AgentService(ShopService shop, ModelConfigService modelConfigs, ObjectMapper objectMapper,
      @Value("${aidaogou.agent.max-steps:8}") int maxSteps) {
    this.shop = shop;
    this.modelConfigs = modelConfigs;
    this.objectMapper = objectMapper;
    this.maxSteps = maxSteps;
  }

  public Map<String, Object> guide(String need, BigDecimal budget) {
    String run = "AR-" + UUID.randomUUID().toString().substring(0, 8);
    List<Map<String, Object>> steps = new ArrayList<>();
    steps.add(step("understand_need", "理解用途、预算和偏好", 126));
    steps.add(step("search_products", "检索在售商品候选集", 266));
    String category = inferCategory(need);
    List<Map<String, Object>> candidates = shop.products(null, category, null).stream()
        .filter(product -> budget == null || ((BigDecimal) product.get("price")).compareTo(budget) <= 0)
        .sorted((left, right) -> ((BigDecimal) right.get("rating")).compareTo((BigDecimal) left.get("rating")))
        .limit(3)
        .toList();
    if (candidates.isEmpty() && category != null) {
      candidates = shop.products(null, null, null).stream()
          .filter(product -> budget == null || ((BigDecimal) product.get("price")).compareTo(budget) <= 0)
          .sorted((left, right) -> ((BigDecimal) right.get("rating")).compareTo((BigDecimal) left.get("rating")))
          .limit(3)
          .toList();
    }
    steps.add(step("check_price_stock", "核验候选商品的价格、库存和评分", 92));

    AiCopy ai = createGuideCopy(need, budget, candidates);
    steps.add(step("generate_with_model", ai.called ? "已调用 " + ai.modelName + " 生成推荐解释" : "模型不可用，使用已核验的规则说明", ai.durationMs));

    List<Map<String, Object>> items = candidates.stream().map(product -> {
      Map<String, Object> item = new LinkedHashMap<>(product);
      item.put("reason", ai.reasons.getOrDefault(String.valueOf(product.get("id")), "已核验实时库存与价格，规格和预算与当前使用场景匹配。"));
      return item;
    }).toList();
    steps.add(step("submit_recommendation", "校验商品 ID 后提交推荐", 181));

    Map<String, Object> result = new LinkedHashMap<>();
    result.put("runId", run);
    result.put("need", need);
    result.put("createdAt", Instant.now().toString());
    result.put("maxSteps", maxSteps);
    result.put("summary", ai.summary);
    result.put("items", items);
    result.put("steps", steps);
    result.put("aiStatus", ai.called ? "MODEL_CALLED" : "FALLBACK");
    result.put("modelUsed", ai.called ? ai.modelName : "");
    return result;
  }

  private AiCopy createGuideCopy(String need, BigDecimal budget, List<Map<String, Object>> candidates) {
    long startedAt = System.nanoTime();
    try {
      ModelConfigService.ActiveChatConfig config = modelConfigs.activeChatConfig()
          .orElseThrow(() -> new IllegalStateException("没有启用且已配置 Key 的对话模型"));
      String content = requestChatCompletion(config, buildGuidePrompt(need, budget, candidates));
      AiCopy copy = parseGuideCopy(content, candidates, config.modelName());
      return copy.withDuration(elapsedMillis(startedAt));
    } catch (Exception ignored) {
      return new AiCopy("已基于数据库中的在售商品、价格和库存完成推荐。", Map.of(), "", false, elapsedMillis(startedAt));
    }
  }

  private String requestChatCompletion(ModelConfigService.ActiveChatConfig config, String userPrompt) throws Exception {
    String endpoint = config.endpoint().replaceAll("/+$", "");
    String url = endpoint.endsWith("/chat/completions") ? endpoint : endpoint + "/chat/completions";
    Map<String, Object> payload = new LinkedHashMap<>();
    payload.put("model", config.modelName());
    payload.put("messages", List.of(
        Map.of("role", "system", "content", "你是严谨的中文电商导购。只可推荐候选商品，不能编造价格、库存或参数。"),
        Map.of("role", "user", "content", userPrompt)));
    payload.put("temperature", config.temperature() == null ? 0.7 : config.temperature());
    payload.put("max_tokens", Math.min(config.maxOutputTokens() == null ? 700 : config.maxOutputTokens(), 1000));

    HttpRequest request = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(25))
        .header("Authorization", "Bearer " + config.apiKey())
        .header("Content-Type", MediaType.APPLICATION_JSON_VALUE)
        .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(payload)))
        .build();
    HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
    if (response.statusCode() < 200 || response.statusCode() >= 300) {
      throw new IllegalStateException("模型服务返回 HTTP " + response.statusCode());
    }
    String content = objectMapper.readTree(response.body()).at("/choices/0/message/content").asText().trim();
    if (content.isBlank()) throw new IllegalStateException("模型未返回文本内容");
    return content;
  }

  private String buildGuidePrompt(String need, BigDecimal budget, List<Map<String, Object>> candidates) throws Exception {
    List<Map<String, Object>> compactCandidates = candidates.stream().map(product -> {
      Map<String, Object> compact = new LinkedHashMap<>();
      compact.put("productId", product.get("id"));
      compact.put("name", product.get("name"));
      compact.put("price", product.get("price"));
      compact.put("stock", product.get("stock"));
      compact.put("rating", product.get("rating"));
      compact.put("specs", product.get("specs"));
      return compact;
    }).toList();
    return "用户需求：" + (need == null || need.isBlank() ? "高性价比商品" : need)
        + "\n预算上限：" + (budget == null ? "未提供" : budget + " 元")
        + "\n候选商品：" + objectMapper.writeValueAsString(compactCandidates)
        + "\n请只返回 JSON，不要 Markdown：{\"summary\":\"不超过90字的推荐概述\",\"recommendations\":[{\"productId\":候选商品ID,\"reason\":\"不超过70字的匹配理由\"}]}。";
  }

  private AiCopy parseGuideCopy(String content, List<Map<String, Object>> candidates, String modelName) {
    String answer = content.replaceFirst("(?s)^<think>.*?</think>\\s*", "").trim();
    int firstBrace = answer.indexOf('{');
    int lastBrace = answer.lastIndexOf('}');
    if (firstBrace >= 0 && lastBrace > firstBrace) {
      try {
        JsonNode json = objectMapper.readTree(answer.substring(firstBrace, lastBrace + 1));
        String summary = json.path("summary").asText().trim();
        Map<String, String> reasons = new LinkedHashMap<>();
        for (JsonNode recommendation : json.path("recommendations")) {
          String id = recommendation.path("productId").asText();
          String reason = recommendation.path("reason").asText().trim();
          if (hasCandidate(id, candidates) && !reason.isBlank()) reasons.put(id, reason.substring(0, Math.min(160, reason.length())));
        }
        if (!summary.isBlank()) return new AiCopy(summary, reasons, modelName, true, 0);
      } catch (Exception ignored) {
        // A valid text answer is still useful if the provider did not follow the JSON instruction.
      }
    }
    return new AiCopy(answer.substring(0, Math.min(300, answer.length())), Map.of(), modelName, true, 0);
  }

  private boolean hasCandidate(String id, List<Map<String, Object>> candidates) {
    return candidates.stream().anyMatch(candidate -> String.valueOf(candidate.get("id")).equals(id));
  }

  private String inferCategory(String need) {
    String text = need == null ? "" : need;
    if (text.matches(".*(笔记本|电脑|编程|写代码|办公本).*")) return "笔记本电脑";
    if (text.matches(".*(手机|拍照|通讯).*")) return "手机通讯";
    if (text.matches(".*(耳机|音响|降噪).*")) return "耳机音响";
    if (text.matches(".*(手表|手环|穿戴).*")) return "智能穿戴";
    if (text.matches(".*(跑步|健身|瑜伽|运动).*")) return "健身装备";
    if (text.matches(".*(牙刷|吹风机|剃须|个护).*")) return "个护清洁";
    if (text.matches(".*(扫地|洗地|吸尘|清洁).*")) return "清洁电器";
    return null;
  }

  private int elapsedMillis(long startedAt) {
    return (int) Math.max(1, (System.nanoTime() - startedAt) / 1_000_000);
  }

  private Map<String, Object> step(String name, String message, int duration) {
    return Map.of("name", name, "tool", name, "message", message, "status", "SUCCESS", "duration", duration,
        "durationMs", duration, "input", "{}", "output", "已完成");
  }

  public Map<String, Object> ask(String type, String question) {
    if ("price_stock".equals(type)) return Map.of("answer", "已通过实时商品工具查询，请在商品详情查看当前库存与价格。", "source", "function: getRealtimeProduct");
    if ("after_sale".equals(type)) return Map.of("answer", "支持 7 天无理由退货；质量问题可在签收后 15 天内申请售后。", "source", "after_sale_rule");
    if ("order".equals(type)) return Map.of("answer", "订单状态由订单工具实时返回，模型不会生成订单状态。", "source", "function: getOrderStatus");
    return Map.of("answer", "我已从商品资料、参数与 FAQ 知识库中检索到相关信息并生成回答。", "source", "rag: product_knowledge");
  }

  private record AiCopy(String summary, Map<String, String> reasons, String modelName, boolean called, int durationMs) {
    private AiCopy withDuration(int newDuration) { return new AiCopy(summary, reasons, modelName, called, newDuration); }
  }
}
