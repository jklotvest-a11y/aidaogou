package com.aidaogou.service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

import org.springframework.jdbc.BadSqlGrammarException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * CRUD service for the after-sale rule directory.
 *
 * The base schema predates the manager fields (type, scenario, processing time
 * and sort order), so reads and writes gracefully fall back to the original
 * title/content/keywords columns until the compatibility migration is applied.
 */
@Service
public class AfterSaleAdminService {
  private final JdbcTemplate jdbc;

  public AfterSaleAdminService(JdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  public List<Map<String, Object>> list(String keyword, String type, String categoryId, String enabled) {
    try {
      StringBuilder sql = new StringBuilder(modernQuery());
      List<Object> args = new ArrayList<>();
      appendFilters(sql, args, keyword, type, categoryId, enabled, true);
      sql.append(" order by sort_order asc,id asc");
      return jdbc.queryForList(sql.toString(), args.toArray()).stream().map(this::publicView).toList();
    } catch (BadSqlGrammarException legacySchema) {
      StringBuilder sql = new StringBuilder(legacyQuery());
      List<Object> args = new ArrayList<>();
      appendFilters(sql, args, keyword, type, categoryId, enabled, false);
      sql.append(" order by id asc");
      return jdbc.queryForList(sql.toString(), args.toArray()).stream().map(row -> {
        Map<String, Object> copy = new LinkedHashMap<>(row);
        String keywords = Objects.toString(row.get("keywords"), "");
        String inferredType = keywords.contains(",") ? keywords.substring(0, keywords.indexOf(',')) : keywords;
        copy.put("rule_type", inferredType.isBlank() ? "售后" : inferredType);
        copy.put("scenario", row.get("content"));
        copy.put("processing_time", "—");
        copy.put("sort_order", row.get("id"));
        return publicView(copy);
      }).toList();
    }
  }

  public Map<String, Object> get(long id) {
    List<Map<String, Object>> rows;
    try {
      rows = jdbc.queryForList(modernQuery() + " and r.id=?", id);
    } catch (BadSqlGrammarException legacySchema) {
      rows = jdbc.queryForList(legacyQuery() + " and r.id=?", id).stream().map(row -> {
        Map<String, Object> copy = new LinkedHashMap<>(row);
        String keywords = Objects.toString(row.get("keywords"), "");
        copy.put("rule_type", keywords.contains(",") ? keywords.substring(0, keywords.indexOf(',')) : keywords);
        copy.put("scenario", row.get("content"));
        copy.put("processing_time", "—");
        copy.put("sort_order", row.get("id"));
        return copy;
      }).toList();
    }
    if (rows.isEmpty()) throw new IllegalArgumentException("售后规则不存在");
    return publicView(rows.get(0));
  }

  @Transactional
  public Map<String, Object> save(Long id, Map<String, Object> request) {
    String title = required(request, "title");
    String type = value(request, "type", "退货");
    String scenario = value(request, "scenario", "");
    String deadline = value(request, "deadline", value(request, "processingTime", ""));
    String content = value(request, "content", scenario);
    String keywords = value(request, "keywords", type);
    Long categoryId = nullableLong(request.get("categoryId"));
    int enabled = booleanValue(request.getOrDefault("enabled", true)) ? 1 : 0;
    int sortOrder = integer(request.get("sortOrder"), id == null ? nextSortOrder() : (int) id.longValue());
    if (scenario.isBlank()) throw new IllegalArgumentException("适用场景不能为空");
    if (deadline.isBlank()) throw new IllegalArgumentException("处理时效不能为空");

    try {
      if (id == null) {
        jdbc.update("insert into after_sale_rule(title,rule_type,category_id,scenario,processing_time,content,keywords,enabled,sort_order) values(?,?,?,?,?,?,?,?,?)",
            title, type, categoryId, scenario, deadline, content, keywords, enabled, sortOrder);
        id = jdbc.queryForObject("select id from after_sale_rule where title=? order by id desc limit 1", Long.class, title);
      } else {
        int updated = jdbc.update("update after_sale_rule set title=?,rule_type=?,category_id=?,scenario=?,processing_time=?,content=?,keywords=?,enabled=?,sort_order=? where id=?",
            title, type, categoryId, scenario, deadline, content, keywords, enabled, sortOrder, id);
        if (updated == 0) throw new IllegalArgumentException("售后规则不存在");
      }
    } catch (BadSqlGrammarException legacySchema) {
      if (id == null) {
        jdbc.update("insert into after_sale_rule(title,category_id,content,keywords,enabled) values(?,?,?,?,?)",
            title, categoryId, scenario, keywords, enabled);
        id = jdbc.queryForObject("select id from after_sale_rule where title=? order by id desc limit 1", Long.class, title);
      } else {
        int updated = jdbc.update("update after_sale_rule set title=?,category_id=?,content=?,keywords=?,enabled=? where id=?",
            title, categoryId, scenario, keywords, enabled, id);
        if (updated == 0) throw new IllegalArgumentException("售后规则不存在");
      }
    }
    if (id == null) throw new IllegalStateException("售后规则保存后无法读取记录");
    return get(id);
  }

  @Transactional
  public void remove(long id) {
    if (jdbc.update("delete from after_sale_rule where id=?", id) == 0) {
      throw new IllegalArgumentException("售后规则不存在");
    }
  }

  private String modernQuery() {
    return """
      select r.id,r.title,r.rule_type,r.category_id,
             coalesce(c.name,'全部分类') as category_name,
             r.scenario,r.processing_time,r.content,r.keywords,r.enabled,r.sort_order,r.updated_at
      from after_sale_rule r
      left join category c on c.id=r.category_id
      where 1=1
      """;
  }

  private String legacyQuery() {
    return """
      select r.id,r.title,r.category_id,
             coalesce(c.name,'全部分类') as category_name,
             r.content,r.keywords,r.enabled,r.updated_at
      from after_sale_rule r
      left join category c on c.id=r.category_id
      where 1=1
      """;
  }

  private void appendFilters(StringBuilder sql, List<Object> args, String keyword, String type, String categoryId, String enabled, boolean modern) {
    if (keyword != null && !keyword.isBlank()) {
      sql.append(" and (r.title like ? or coalesce(r.keywords,'') like ?)");
      String value = "%" + keyword.trim() + "%";
      args.add(value);
      args.add(value);
    }
    if (type != null && !type.isBlank()) {
      if (modern) {
        sql.append(" and r.rule_type=?");
        args.add(type.trim());
      } else {
        sql.append(" and r.keywords like ?");
        args.add(type.trim() + "%");
      }
    }
    if (categoryId != null && !categoryId.isBlank() && !"全部分类".equals(categoryId)) {
      if (isNumber(categoryId)) {
        sql.append(" and r.category_id=?");
        args.add(Long.parseLong(categoryId));
      } else {
        sql.append(" and coalesce(c.name,'')=?");
        args.add(categoryId.trim());
      }
    }
    if (enabled != null && !enabled.isBlank()) {
      sql.append(" and r.enabled=?");
      args.add("1".equals(enabled) ? 1 : 0);
    }
  }

  private Map<String, Object> publicView(Map<String, Object> row) {
    Map<String, Object> view = new LinkedHashMap<>();
    view.put("id", row.get("id"));
    view.put("title", row.get("title"));
    view.put("type", Objects.toString(row.get("rule_type"), "售后"));
    view.put("categoryId", row.get("category_id"));
    view.put("categoryName", Objects.toString(row.get("category_name"), "全部分类"));
    view.put("scenario", Objects.toString(row.get("scenario"), ""));
    view.put("deadline", Objects.toString(row.get("processing_time"), "—"));
    view.put("content", Objects.toString(row.get("content"), ""));
    view.put("keywords", Objects.toString(row.get("keywords"), ""));
    view.put("enabled", booleanValue(row.get("enabled")));
    view.put("sortOrder", integer(row.get("sort_order"), (int) number(row.get("id"), 0)));
    view.put("updatedAt", Objects.toString(row.get("updated_at"), ""));
    return view;
  }

  private int nextSortOrder() {
    try {
      Number value = jdbc.queryForObject("select coalesce(max(sort_order),0)+1 from after_sale_rule", Number.class);
      return value == null ? 1 : value.intValue();
    } catch (BadSqlGrammarException ignored) {
      Number value = jdbc.queryForObject("select count(*)+1 from after_sale_rule", Number.class);
      return value == null ? 1 : value.intValue();
    }
  }

  private String required(Map<String, Object> request, String key) {
    String value = value(request, key, "");
    if (value.isBlank()) throw new IllegalArgumentException(key + " 不能为空");
    return value;
  }

  private String value(Map<String, Object> request, String key, String fallback) {
    String value = Objects.toString(request.get(key), fallback);
    return value == null ? fallback : value.trim();
  }

  private Long nullableLong(Object raw) {
    if (raw == null || String.valueOf(raw).isBlank() || "全部分类".equals(String.valueOf(raw))) return null;
    try {
      return Long.valueOf(String.valueOf(raw));
    } catch (NumberFormatException ignored) {
      try {
        return jdbc.queryForObject("select id from category where name=? limit 1", Long.class, String.valueOf(raw));
      } catch (Exception ignoredAgain) {
        return null;
      }
    }
  }

  private int integer(Object raw, int fallback) {
    if (raw == null || String.valueOf(raw).isBlank()) return fallback;
    try {
      return Math.max(0, Integer.parseInt(String.valueOf(raw)));
    } catch (NumberFormatException ignored) {
      return fallback;
    }
  }

  private long number(Object raw, long fallback) {
    if (raw instanceof Number value) return value.longValue();
    try {
      return raw == null ? fallback : Long.parseLong(String.valueOf(raw));
    } catch (NumberFormatException ignored) {
      return fallback;
    }
  }

  private boolean booleanValue(Object raw) {
    if (raw instanceof Boolean value) return value;
    if (raw instanceof Number value) return value.intValue() == 1;
    String value = Objects.toString(raw, "false");
    return "1".equals(value) || "true".equalsIgnoreCase(value) || "yes".equalsIgnoreCase(value);
  }

  private boolean isNumber(String value) {
    return value != null && value.matches("\\d+");
  }
}
