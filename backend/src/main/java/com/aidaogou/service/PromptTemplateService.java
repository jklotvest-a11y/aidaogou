package com.aidaogou.service;

import com.aidaogou.domain.Product;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.jdbc.BadSqlGrammarException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Administrator-managed Prompt templates plus a safe, traceable guide debug run. */
@Service
public class PromptTemplateService {
  private static final Set<String> BUSINESS_TYPES = Set.of("GUIDE", "QA", "REVIEW", "OPERATE");
  /** Accept both the screenshot-style {variable} syntax and legacy {{variable}} syntax. */
  private static final Pattern VARIABLE = Pattern.compile("\\{\\{?([a-zA-Z0-9_]+)\\}\\}?");
  private final JdbcTemplate jdbc;
  private final AgentService agent;

  public PromptTemplateService(JdbcTemplate jdbc, AgentService agent) {
    this.jdbc = jdbc;
    this.agent = agent;
  }

  public List<Map<String, Object>> list(String code, String name, String businessType) {
    try {
      return jdbc.queryForList(modernSelect()).stream()
          .map(this::publicView)
          .filter(row -> matches(row, code, name, businessType))
          .toList();
    } catch (BadSqlGrammarException legacySchema) {
      return jdbc.queryForList(legacySelect()).stream()
          .map(this::publicView)
          .filter(row -> matches(row, code, name, businessType))
          .toList();
    }
  }

  @Transactional
  public Map<String, Object> save(Long id, Map<String, Object> request) {
    String code = required(request, "code").toUpperCase(Locale.ROOT);
    if (!code.matches("[A-Z][A-Z0-9_]{2,63}")) {
      throw new IllegalArgumentException("模板编码只能包含大写字母、数字和下划线");
    }
    String name = required(request, "name");
    String businessType = Objects.toString(request.getOrDefault("businessType", "GUIDE"), "GUIDE").toUpperCase(Locale.ROOT);
    if (!BUSINESS_TYPES.contains(businessType)) throw new IllegalArgumentException("业务类型不正确");
    String systemPrompt = required(request, "systemPrompt");
    String userPrompt = required(request, "userPrompt");
    int version = integer(request.getOrDefault("version", 1), "版本号");
    if (version < 1) throw new IllegalArgumentException("版本号必须大于 0");
    boolean enabled = booleanValue(request.getOrDefault("enabled", true));

    try {
      if (id == null) {
        jdbc.update("insert into prompt_template(code,name,business_type,content,system_prompt,user_prompt,output_format,usage_description,version,enabled) values(?,?,?,?,?,?,?,?,?,?)",
            code, name, businessType, systemPrompt, systemPrompt, userPrompt, request.getOrDefault("outputFormat", ""), request.getOrDefault("usageDescription", ""), version, enabled);
        id = jdbc.queryForObject("select last_insert_id()", Long.class);
      } else {
        jdbc.update("update prompt_template set code=?,name=?,business_type=?,content=?,system_prompt=?,user_prompt=?,output_format=?,usage_description=?,version=?,enabled=? where id=?",
            code, name, businessType, systemPrompt, systemPrompt, userPrompt, request.getOrDefault("outputFormat", ""), request.getOrDefault("usageDescription", ""), version, enabled, id);
      }
    } catch (BadSqlGrammarException legacySchema) {
      if (id == null) {
        jdbc.update("insert into prompt_template(code,name,content,version,enabled) values(?,?,?,?,?)",
            code, name, systemPrompt, version, enabled);
        id = jdbc.queryForObject("select last_insert_id()", Long.class);
      } else {
        jdbc.update("update prompt_template set code=?,name=?,content=?,version=?,enabled=? where id=?",
            code, name, systemPrompt, version, enabled, id);
      }
    }
    return find(id);
  }

  @Transactional
  public void remove(long id) {
    if (jdbc.update("delete from prompt_template where id=?", id) == 0) {
      throw new IllegalArgumentException("Prompt 模板不存在");
    }
  }

  public Map<String, Object> debug(long id, Map<String, Object> input) {
    Map<String, Object> row = findRow(id);
    String systemPrompt = Objects.toString(row.get("system_prompt"), Objects.toString(row.get("content"), ""));
    String userPrompt = Objects.toString(row.get("user_prompt"), "");
    String need = Objects.toString(input.getOrDefault("userNeed", ""), "").trim();
    if (need.isBlank()) throw new IllegalArgumentException("用户需求不能为空");
    String budgetText = Objects.toString(input.getOrDefault("budget", ""), "");
    BigDecimal budget = null;
    if (!budgetText.isBlank()) {
      try {
        budget = new BigDecimal(budgetText);
      } catch (NumberFormatException e) {
        throw new IllegalArgumentException("预算格式不正确");
      }
    }
    Map<String, String> values = new HashMap<>();
    values.put("userNeed", need);
    values.put("userQuestion", need);
    values.put("question", need);
    values.put("context", Objects.toString(input.getOrDefault("context", "未提供检索资料"), "未提供检索资料"));
    values.put("product", Objects.toString(input.getOrDefault("product", "未提供商品信息"), "未提供商品信息"));
    values.put("reviews", Objects.toString(input.getOrDefault("reviews", "未提供用户评价"), "未提供用户评价"));
    values.put("budget", budgetText);
    values.put("referenceProduct", Objects.toString(input.getOrDefault("referenceProduct", "未指定"), "未指定"));
    values.put("candidates", Objects.toString(input.getOrDefault("candidates", "未提供候选商品"), "未提供候选商品"));
    values.put("metrics", Objects.toString(input.getOrDefault("metrics", "未提供运营指标"), "未提供运营指标"));
    values.put("products", Objects.toString(input.getOrDefault("products", "未提供商品数据"), "未提供商品数据"));
    String renderedPrompt = render(systemPrompt, values) + "\n\n" + render(userPrompt, values);
    Map<String, Object> guide = agent.guide(need, budget);

    Map<String, Object> result = new LinkedHashMap<>();
    result.put("templateCode", row.get("code"));
    result.put("prompt", renderedPrompt);
    result.put("summary", "已完成需求解析、候选检索、价格库存核验和推荐理由生成。");
    result.put("structuredDemand", Map.of(
        "category", need.matches(".*(笔记|电脑|编程|办公).*") ? "笔记本电脑" : "数码产品",
        "budget", budget == null ? 0 : budget,
        "useCase", need,
        "preferences", List.of("匹配预算", "真实库存", "可解释理由"),
        "constraints", List.of()));
    result.put("steps", guide.getOrDefault("steps", List.of()));
    result.put("recommendations", recommendationViews(guide.getOrDefault("recommendations", List.of())));
    result.put("createdAt", Instant.now().toString());
    return result;
  }

  private Map<String, Object> find(long id) {
    return publicView(findRow(id));
  }

  private Map<String, Object> findRow(long id) {
    try {
      return jdbc.queryForList(modernSelect() + " where id=?", id).stream().findFirst()
          .orElseThrow(() -> new IllegalArgumentException("Prompt 模板不存在"));
    } catch (BadSqlGrammarException legacySchema) {
      return jdbc.queryForList(legacySelect() + " where id=?", id).stream().findFirst()
          .orElseThrow(() -> new IllegalArgumentException("Prompt 模板不存在"));
    }
  }

  private boolean matches(Map<String, Object> row, String code, String name, String type) {
    String rowCode = Objects.toString(row.get("code"), "").toLowerCase(Locale.ROOT);
    String rowName = Objects.toString(row.get("name"), "").toLowerCase(Locale.ROOT);
    return (code == null || code.isBlank() || rowCode.contains(code.toLowerCase(Locale.ROOT)))
        && (name == null || name.isBlank() || rowName.contains(name.toLowerCase(Locale.ROOT)))
        && (type == null || type.isBlank() || type.equalsIgnoreCase(Objects.toString(row.get("businessType"), "")));
  }

  private Map<String, Object> publicView(Map<String, Object> row) {
    Map<String, Object> view = new LinkedHashMap<>();
    view.put("id", row.get("id"));
    view.put("code", row.get("code"));
    view.put("name", row.get("name"));
    view.put("businessType", row.getOrDefault("business_type", "GUIDE"));
    view.put("systemPrompt", row.getOrDefault("system_prompt", row.getOrDefault("content", "")));
    view.put("userPrompt", row.getOrDefault("user_prompt", ""));
    view.put("outputFormat", row.getOrDefault("output_format", ""));
    view.put("usageDescription", row.getOrDefault("usage_description", ""));
    view.put("version", row.getOrDefault("version", 1));
    view.put("enabled", booleanValue(row.get("enabled")));
    view.put("updatedAt", String.valueOf(row.getOrDefault("updated_at", row.getOrDefault("created_at", ""))));
    return view;
  }

  private String modernSelect() {
    return "select id,code,name,business_type,content,system_prompt,user_prompt,output_format,usage_description,version,enabled,updated_at from prompt_template";
  }

  private String legacySelect() {
    return "select id,code,name,content,version,enabled from prompt_template";
  }

  private String render(String template, Map<String, String> values) {
    Matcher matcher = VARIABLE.matcher(template == null ? "" : template);
    StringBuffer output = new StringBuffer();
    while (matcher.find()) {
      String value = values.get(matcher.group(1));
      matcher.appendReplacement(output, Matcher.quoteReplacement(value == null ? matcher.group(0) : value));
    }
    matcher.appendTail(output);
    return output.toString();
  }

  /**
   * Keep the debug contract stable even though AgentService stores the Product
   * record and snapshot fields separately. The frontend should never need to
   * know which persistence/agent shape produced a recommendation.
   */
  private List<Map<String, Object>> recommendationViews(Object raw) {
    List<Map<String, Object>> views = new ArrayList<>();
    if (!(raw instanceof Iterable<?> recommendations)) return views;
    for (Object item : recommendations) {
      if (!(item instanceof Map<?, ?> entry)) continue;
      Object product = entry.get("product");
      Map<String, Object> view = new LinkedHashMap<>();
      if (product instanceof Product p) {
        view.put("id", p.id());
        view.put("name", p.name());
        view.put("brand", p.brand());
        view.put("category", p.category());
        view.put("specs", p.specs());
      } else if (product instanceof Map<?, ?> p) {
        view.put("id", p.get("id"));
        view.put("name", p.get("name"));
        view.put("brand", p.get("brand"));
        view.put("category", p.get("category"));
        view.put("specs", p.get("specs"));
      }
      Object reason = entry.get("reason");
      Object priceSnapshot = entry.get("priceSnapshot");
      Object stockSnapshot = entry.get("stockSnapshot");
      if (product instanceof Product p) {
        if (priceSnapshot == null) priceSnapshot = p.price();
        if (stockSnapshot == null) stockSnapshot = p.stock();
      }
      view.put("reason", reason == null ? "已根据真实商品资料完成匹配。" : reason);
      view.put("price", priceSnapshot);
      view.put("stock", stockSnapshot);
      views.add(view);
    }
    return views;
  }

  private String required(Map<String, Object> request, String key) {
    String value = Objects.toString(request.get(key), "").trim();
    if (value.isBlank()) throw new IllegalArgumentException(key + " 不能为空");
    return value;
  }

  private int integer(Object raw, String label) {
    try {
      return Integer.parseInt(String.valueOf(raw));
    } catch (NumberFormatException e) {
      throw new IllegalArgumentException(label + "必须是整数");
    }
  }

  private boolean booleanValue(Object raw) {
    if (raw instanceof Boolean value) return value;
    if (raw instanceof Number value) return value.intValue() == 1;
    return "1".equals(String.valueOf(raw)) || "true".equalsIgnoreCase(String.valueOf(raw));
  }
}
