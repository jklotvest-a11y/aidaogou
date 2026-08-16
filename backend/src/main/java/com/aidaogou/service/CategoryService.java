package com.aidaogou.service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.springframework.jdbc.BadSqlGrammarException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Admin category directory backed by the category table. */
@Service
public class CategoryService {
  private final JdbcTemplate jdbc;

  public CategoryService(JdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  public List<Map<String, Object>> list(String keyword, String status) {
    StringBuilder sql = new StringBuilder("select id,name,icon,sort_order,status,description,updated_at from category where 1=1");
    List<Object> args = new ArrayList<>();
    appendFilters(sql, args, keyword, status);
    sql.append(" order by sort_order asc,id asc");
    try {
      return jdbc.queryForList(sql.toString(), args.toArray()).stream().map(this::publicView).toList();
    } catch (BadSqlGrammarException legacySchema) {
      StringBuilder fallback = new StringBuilder("select id,name,sort_order,status from category where 1=1");
      List<Object> fallbackArgs = new ArrayList<>();
      if (keyword != null && !keyword.isBlank()) {
        fallback.append(" and name like ?");
        fallbackArgs.add("%" + keyword.trim() + "%");
      }
      if (status != null && !status.isBlank()) {
        fallback.append(" and status=?");
        fallbackArgs.add(statusValue(status));
      }
      fallback.append(" order by sort_order asc,id asc");
      return jdbc.queryForList(fallback.toString(), fallbackArgs.toArray()).stream().map(row -> {
        row.put("icon", "▦");
        row.put("description", "");
        row.put("updated_at", "");
        return publicView(row);
      }).toList();
    }
  }

  @Transactional
  public Map<String, Object> create(Map<String, Object> request) {
    String name = required(request, "name");
    if (existsByName(name, null)) throw new IllegalArgumentException("分类名称已存在");
    String icon = value(request, "icon", "▦");
    String description = value(request, "description", "");
    int sortOrder = integer(request.get("sortOrder"), 1);
    int status = statusValue(request.get("status"));
    try {
      jdbc.update("insert into category(name,icon,sort_order,status,description) values(?,?,?,?,?)", name, icon, sortOrder, status, description);
    } catch (BadSqlGrammarException legacySchema) {
      jdbc.update("insert into category(name,sort_order,status) values(?,?,?)", name, sortOrder, status);
    }
    return getByName(name);
  }

  @Transactional
  public Map<String, Object> update(long id, Map<String, Object> request) {
    String name = required(request, "name");
    if (existsByName(name, id)) throw new IllegalArgumentException("分类名称已存在");
    String icon = value(request, "icon", "▦");
    String description = value(request, "description", "");
    int sortOrder = integer(request.get("sortOrder"), 1);
    int status = statusValue(request.get("status"));
    try {
      jdbc.update("update category set name=?,icon=?,sort_order=?,status=?,description=? where id=?", name, icon, sortOrder, status, description, id);
    } catch (BadSqlGrammarException legacySchema) {
      jdbc.update("update category set name=?,sort_order=?,status=? where id=?", name, sortOrder, status, id);
    }
    return get(id);
  }

  @Transactional
  public void disable(long id) {
    int updated = jdbc.update("update category set status=0 where id=?", id);
    if (updated == 0) throw new IllegalArgumentException("分类不存在");
  }

  private Map<String, Object> get(long id) {
    try {
      List<Map<String, Object>> rows = jdbc.queryForList("select id,name,icon,sort_order,status,description,updated_at from category where id=?", id);
      if (rows.isEmpty()) throw new IllegalArgumentException("分类不存在");
      return publicView(rows.get(0));
    } catch (BadSqlGrammarException legacySchema) {
      List<Map<String, Object>> rows = jdbc.queryForList("select id,name,sort_order,status from category where id=?", id);
      if (rows.isEmpty()) throw new IllegalArgumentException("分类不存在");
      Map<String, Object> row = rows.get(0);
      row.put("icon", "▦"); row.put("description", ""); row.put("updated_at", "");
      return publicView(row);
    }
  }

  private Map<String, Object> getByName(String name) {
    try {
      return publicView(jdbc.queryForMap("select id,name,icon,sort_order,status,description,updated_at from category where name=?", name));
    } catch (BadSqlGrammarException legacySchema) {
      Map<String, Object> row = jdbc.queryForMap("select id,name,sort_order,status from category where name=?", name);
      row.put("icon", "▦"); row.put("description", ""); row.put("updated_at", "");
      return publicView(row);
    }
  }

  private boolean existsByName(String name, Long exceptId) {
    String sql = "select count(*) from category where name=?" + (exceptId == null ? "" : " and id<>?");
    Number count = exceptId == null ? jdbc.queryForObject(sql, Number.class, name) : jdbc.queryForObject(sql, Number.class, name, exceptId);
    return count != null && count.longValue() > 0;
  }

  private void appendFilters(StringBuilder sql, List<Object> args, String keyword, String status) {
    if (keyword != null && !keyword.isBlank()) {
      sql.append(" and (name like ? or coalesce(description,'') like ?)");
      String value = "%" + keyword.trim() + "%";
      args.add(value); args.add(value);
    }
    if (status != null && !status.isBlank()) {
      sql.append(" and status=?");
      args.add(statusValue(status));
    }
  }

  private Map<String, Object> publicView(Map<String, Object> row) {
    Map<String, Object> view = new LinkedHashMap<>();
    view.put("id", row.get("id"));
    view.put("name", row.get("name"));
    view.put("icon", row.getOrDefault("icon", "▦"));
    view.put("sortOrder", row.getOrDefault("sort_order", 1));
    view.put("status", ((Number) row.getOrDefault("status", 1)).intValue() == 1);
    view.put("description", row.getOrDefault("description", ""));
    view.put("updatedAt", String.valueOf(row.getOrDefault("updated_at", "")));
    return view;
  }

  private String required(Map<String, Object> request, String key) {
    String value = value(request, key, "");
    if (value.isBlank()) throw new IllegalArgumentException("分类名称不能为空");
    return value;
  }

  private String value(Map<String, Object> request, String key, String fallback) {
    String value = Objects.toString(request.get(key), fallback);
    return value == null ? fallback : value.trim();
  }

  private int integer(Object raw, int fallback) {
    if (raw == null || String.valueOf(raw).isBlank()) return fallback;
    if (raw instanceof Number number) return Math.max(0, number.intValue());
    try { return Math.max(0, Integer.parseInt(String.valueOf(raw))); }
    catch (NumberFormatException e) { throw new IllegalArgumentException("排序必须是整数"); }
  }

  private int statusValue(Object raw) {
    if (raw instanceof Boolean bool) return bool ? 1 : 0;
    String value = Objects.toString(raw, "1").trim();
    return "0".equals(value) || "false".equalsIgnoreCase(value) ? 0 : 1;
  }
}
