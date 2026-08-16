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

/** CRUD directory for the Function Tool center shown in the admin console. */
@Service
public class FunctionToolService {
  private final JdbcTemplate jdbc;

  public FunctionToolService(JdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  public List<Map<String, Object>> list(String code, String name, String toolType, String enabled) {
    try {
      StringBuilder sql = new StringBuilder(modernSelect());
      List<Object> args = new ArrayList<>();
      appendFilters(sql, args, code, name, toolType, enabled, true);
      sql.append(" order by sort_order asc,id asc");
      return jdbc.queryForList(sql.toString(), args.toArray()).stream().map(this::publicView).toList();
    } catch (BadSqlGrammarException legacySchema) {
      StringBuilder sql = new StringBuilder(legacySelect());
      List<Object> args = new ArrayList<>();
      appendFilters(sql, args, code, name, toolType, enabled, false);
      sql.append(" order by id asc");
      return jdbc.queryForList(sql.toString(), args.toArray()).stream().map(this::publicView).toList();
    }
  }

  public Map<String, Object> get(long id) {
    try {
      return jdbc.queryForList(modernSelect() + " and id=?", id).stream().findFirst()
          .map(this::publicView).orElseThrow(() -> new IllegalArgumentException("Function Tool 不存在"));
    } catch (BadSqlGrammarException legacySchema) {
      return jdbc.queryForList(legacySelect() + " and id=?", id).stream().findFirst()
          .map(this::publicView).orElseThrow(() -> new IllegalArgumentException("Function Tool 不存在"));
    }
  }

  @Transactional
  public Map<String, Object> save(Long id, Map<String, Object> request) {
    String code = required(request, "code").toUpperCase(Locale.ROOT);
    if (!code.matches("[A-Z][A-Z0-9_]{2,63}")) throw new IllegalArgumentException("工具编码只能包含大写字母、数字和下划线");
    String name = required(request, "name");
    String toolType = value(request, "toolType", "商品");
    String callMethod = value(request, "callMethod", "SERVICE").toUpperCase(Locale.ROOT);
    String serviceBean = required(request, "serviceBean");
    String methodName = required(request, "methodName");
    String description = value(request, "description", "");
    String parametersSchema = value(request, "parametersSchema", "{}");
    String resultSchema = value(request, "resultSchema", "{}");
    boolean enabled = booleanValue(request.getOrDefault("enabled", true));
    int sortOrder = integer(request.get("sortOrder"), id == null ? nextSortOrder() : (int) id.longValue());

    try {
      if (id == null) {
        jdbc.update("insert into function_tool(code,name,tool_type,call_method,service_bean,method_name,description,parameters_schema,result_schema,enabled,sort_order) values(?,?,?,?,?,?,?,?,?,?,?)",
            code, name, toolType, callMethod, serviceBean, methodName, description, parametersSchema, resultSchema, enabled, sortOrder);
        id = jdbc.queryForObject("select id from function_tool where code=?", Long.class, code);
      } else {
        int updated = jdbc.update("update function_tool set code=?,name=?,tool_type=?,call_method=?,service_bean=?,method_name=?,description=?,parameters_schema=?,result_schema=?,enabled=?,sort_order=? where id=?",
            code, name, toolType, callMethod, serviceBean, methodName, description, parametersSchema, resultSchema, enabled, sortOrder, id);
        if (updated == 0) throw new IllegalArgumentException("Function Tool 不存在");
      }
    } catch (BadSqlGrammarException legacySchema) {
      if (id == null) {
        jdbc.update("insert into function_tool(code,name,description,parameters_schema,enabled) values(?,?,?,?,?)",
            code, name, description, parametersSchema, enabled);
        id = jdbc.queryForObject("select id from function_tool where code=?", Long.class, code);
      } else {
        int updated = jdbc.update("update function_tool set code=?,name=?,description=?,parameters_schema=?,enabled=? where id=?",
            code, name, description, parametersSchema, enabled, id);
        if (updated == 0) throw new IllegalArgumentException("Function Tool 不存在");
      }
    }
    if (id == null) throw new IllegalStateException("工具保存后无法读取记录");
    return get(id);
  }

  @Transactional
  public void remove(long id) {
    if (jdbc.update("delete from function_tool where id=?", id) == 0) throw new IllegalArgumentException("Function Tool 不存在");
  }

  private String modernSelect() {
    return "select id,code,name,tool_type,call_method,service_bean,method_name,description,parameters_schema,result_schema,enabled,sort_order,updated_at from function_tool where 1=1";
  }

  private String legacySelect() {
    return "select id,code,name,description,parameters_schema,enabled,created_at as updated_at from function_tool where 1=1";
  }

  private void appendFilters(StringBuilder sql, List<Object> args, String code, String name, String toolType, String enabled, boolean modern) {
    if (code != null && !code.isBlank()) {
      sql.append(" and code like ?");
      args.add("%" + code.trim() + "%");
    }
    if (name != null && !name.isBlank()) {
      sql.append(" and name like ?");
      args.add("%" + name.trim() + "%");
    }
    if (modern && toolType != null && !toolType.isBlank()) {
      sql.append(" and tool_type=?");
      args.add(toolType.trim());
    }
    if (enabled != null && !enabled.isBlank()) {
      sql.append(" and enabled=?");
      args.add("1".equals(enabled) ? 1 : 0);
    }
  }

  private Map<String, Object> publicView(Map<String, Object> row) {
    Map<String, Object> view = new LinkedHashMap<>();
    view.put("id", row.get("id"));
    view.put("code", row.get("code"));
    view.put("name", row.get("name"));
    view.put("toolType", Objects.toString(row.get("tool_type"), "商品"));
    view.put("callMethod", Objects.toString(row.get("call_method"), "SERVICE"));
    view.put("serviceBean", Objects.toString(row.get("service_bean"), "—"));
    view.put("methodName", Objects.toString(row.get("method_name"), "—"));
    view.put("description", Objects.toString(row.get("description"), ""));
    view.put("parametersSchema", Objects.toString(row.get("parameters_schema"), "{}"));
    view.put("resultSchema", Objects.toString(row.get("result_schema"), "{}"));
    view.put("enabled", booleanValue(row.get("enabled")));
    view.put("sortOrder", integer(row.get("sort_order"), number(row.get("id"), 0)));
    view.put("updatedAt", Objects.toString(row.get("updated_at"), ""));
    return view;
  }

  private int nextSortOrder() {
    try {
      Number value = jdbc.queryForObject("select coalesce(max(sort_order),0)+1 from function_tool", Number.class);
      return value == null ? 1 : value.intValue();
    } catch (BadSqlGrammarException ignored) {
      Number value = jdbc.queryForObject("select count(*)+1 from function_tool", Number.class);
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

  private int integer(Object raw, int fallback) {
    if (raw == null || String.valueOf(raw).isBlank()) return fallback;
    try { return Math.max(0, Integer.parseInt(String.valueOf(raw))); } catch (NumberFormatException ignored) { return fallback; }
  }

  private int number(Object raw, int fallback) {
    if (raw instanceof Number value) return value.intValue();
    try { return raw == null ? fallback : Integer.parseInt(String.valueOf(raw)); } catch (NumberFormatException ignored) { return fallback; }
  }

  private boolean booleanValue(Object raw) {
    if (raw instanceof Boolean value) return value;
    if (raw instanceof Number value) return value.intValue() == 1;
    String value = Objects.toString(raw, "false");
    return "1".equals(value) || "true".equalsIgnoreCase(value) || "yes".equalsIgnoreCase(value);
  }
}
