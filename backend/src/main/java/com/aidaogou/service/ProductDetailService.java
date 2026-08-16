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

/** Structured product detail and parameter editor used by the management console. */
@Service
public class ProductDetailService {
  private final JdbcTemplate jdbc;

  public ProductDetailService(JdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  public Map<String, Object> get(long productId) {
    List<Map<String, Object>> rows;
    try {
      rows = jdbc.queryForList(
          "select id,product_no,name,category,brand,status,cover_url,description,package_info,after_sale,ai_summary,selling_points from product where id=?",
          productId);
    } catch (BadSqlGrammarException legacySchema) {
      rows = jdbc.queryForList(
          "select id,name,category,brand,status,cover_url,description,selling_points from product where id=?",
          productId);
    }
    if (rows.isEmpty()) throw new IllegalArgumentException("商品不存在");
    return publicView(rows.get(0));
  }

  @Transactional
  public Map<String, Object> update(long productId, Map<String, Object> request) {
    String description = text(request, "description", "");
    String packageInfo = text(request, "packageInfo", "");
    String afterSale = text(request, "afterSale", "");
    String aiSummary = text(request, "aiSummary", "");
    try {
      int updated = jdbc.update(
          "update product set description=?,package_info=?,after_sale=?,ai_summary=? where id=?",
          description, packageInfo, afterSale, aiSummary, productId);
      if (updated == 0) throw new IllegalArgumentException("商品不存在");
    } catch (BadSqlGrammarException legacySchema) {
      int updated = jdbc.update("update product set description=? where id=?", description, productId);
      if (updated == 0) throw new IllegalArgumentException("商品不存在");
    }
    if (request.get("params") instanceof List<?> list) syncParams(productId, list);
    return get(productId);
  }

  @Transactional
  public Map<String, Object> createParam(long productId, Map<String, Object> request) {
    ensureProduct(productId);
    String groupName = required(request, "groupName", "参数分组");
    String name = required(request, "name", "参数名称");
    String value = required(request, "value", "参数值");
    int sortOrder = integer(request.get("sortOrder"), 0);
    int core = booleanValue(request.get("core")) ? 1 : 0;
    try {
      jdbc.update(
          "insert into product_param(product_id,group_name,param_name,param_value,is_core,sort_order) values(?,?,?,?,?,?)",
          productId, groupName, name, value, core, sortOrder);
    } catch (BadSqlGrammarException legacySchema) {
      throw new IllegalStateException("商品参数表不存在，请先执行数据库迁移");
    }
    return latestParam(productId);
  }

  @Transactional
  public Map<String, Object> updateParam(long productId, long paramId, Map<String, Object> request) {
    ensureProduct(productId);
    String groupName = required(request, "groupName", "参数分组");
    String name = required(request, "name", "参数名称");
    String value = required(request, "value", "参数值");
    int sortOrder = integer(request.get("sortOrder"), 0);
    int core = booleanValue(request.get("core")) ? 1 : 0;
    try {
      int updated = jdbc.update(
          "update product_param set group_name=?,param_name=?,param_value=?,is_core=?,sort_order=? where id=? and product_id=?",
          groupName, name, value, core, sortOrder, paramId, productId);
      if (updated == 0) throw new IllegalArgumentException("商品参数不存在");
    } catch (BadSqlGrammarException legacySchema) {
      throw new IllegalStateException("商品参数表不存在，请先执行数据库迁移");
    }
    return getParam(productId, paramId);
  }

  @Transactional
  public void deleteParam(long productId, long paramId) {
    ensureProduct(productId);
    try {
      int updated = jdbc.update("delete from product_param where id=? and product_id=?", paramId, productId);
      if (updated == 0) throw new IllegalArgumentException("商品参数不存在");
    } catch (BadSqlGrammarException legacySchema) {
      throw new IllegalStateException("商品参数表不存在，请先执行数据库迁移");
    }
  }

  private Map<String, Object> publicView(Map<String, Object> row) {
    long id = number(row.get("id"));
    Map<String, Object> view = new LinkedHashMap<>();
    view.put("id", id);
    view.put("productNo", Objects.toString(row.get("product_no"), String.format("SP20260626%04d", id)));
    view.put("name", row.getOrDefault("name", ""));
    view.put("category", row.getOrDefault("category", ""));
    view.put("brand", row.getOrDefault("brand", ""));
    view.put("status", booleanValue(row.getOrDefault("status", true)));
    view.put("coverUrl", row.getOrDefault("cover_url", ""));
    view.put("description", text(row, "description", ""));
    view.put("packageInfo", text(row, "package_info", "主机、说明书、电源适配器、保修卡，具体以实际发货清单为准。"));
    view.put("afterSale", text(row, "after_sale", "支持 7 天无理由退换；质量问题按品牌官方政策享受保修服务。"));
    String summary = text(row, "ai_summary", "");
    if (summary.isBlank()) summary = text(row, "selling_points", "");
    view.put("aiSummary", summary);
    view.put("params", loadParams(id));
    return view;
  }

  private List<Map<String, Object>> loadParams(long productId) {
    try {
      return jdbc.queryForList(
          "select id,group_name,param_name,param_value,is_core,sort_order from product_param where product_id=? order by sort_order asc,id asc",
          productId).stream().map(this::paramView).toList();
    } catch (BadSqlGrammarException legacySchema) {
      return List.of();
    }
  }

  private Map<String, Object> latestParam(long productId) {
    List<Map<String, Object>> rows = jdbc.queryForList(
        "select id,group_name,param_name,param_value,is_core,sort_order from product_param where product_id=? order by id desc limit 1",
        productId);
    if (rows.isEmpty()) throw new IllegalStateException("商品参数保存后无法读取");
    return paramView(rows.get(0));
  }

  private Map<String, Object> getParam(long productId, long paramId) {
    List<Map<String, Object>> rows = jdbc.queryForList(
        "select id,group_name,param_name,param_value,is_core,sort_order from product_param where id=? and product_id=?",
        paramId, productId);
    if (rows.isEmpty()) throw new IllegalArgumentException("商品参数不存在");
    return paramView(rows.get(0));
  }

  private Map<String, Object> paramView(Map<String, Object> row) {
    Map<String, Object> view = new LinkedHashMap<>();
    view.put("id", row.get("id"));
    view.put("groupName", row.getOrDefault("group_name", ""));
    view.put("name", row.getOrDefault("param_name", ""));
    view.put("value", row.getOrDefault("param_value", ""));
    view.put("core", booleanValue(row.getOrDefault("is_core", false)));
    view.put("sortOrder", number(row.get("sort_order")));
    return view;
  }

  private void syncParams(long productId, List<?> rawParams) {
    try {
      jdbc.update("delete from product_param where product_id=?", productId);
      for (Object raw : rawParams) {
        if (!(raw instanceof Map<?, ?> rawMap)) continue;
        Map<String, Object> param = new LinkedHashMap<>();
        rawMap.forEach((key, value) -> param.put(String.valueOf(key), value));
        String groupName = required(param, "groupName", "参数分组");
        String name = required(param, "name", "参数名称");
        String value = required(param, "value", "参数值");
        jdbc.update(
            "insert into product_param(product_id,group_name,param_name,param_value,is_core,sort_order) values(?,?,?,?,?,?)",
            productId, groupName, name, value, booleanValue(param.get("core")) ? 1 : 0, integer(param.get("sortOrder"), 0));
      }
    } catch (BadSqlGrammarException legacySchema) {
      throw new IllegalStateException("商品参数表不存在，请先执行数据库迁移");
    }
  }

  private void ensureProduct(long productId) {
    if (getProductRow(productId).isEmpty()) throw new IllegalArgumentException("商品不存在");
  }

  private List<Map<String, Object>> getProductRow(long productId) {
    return jdbc.queryForList("select id from product where id=?", productId);
  }

  private String required(Map<String, Object> request, String key, String label) {
    String value = text(request, key, "");
    if (value.isBlank()) throw new IllegalArgumentException(label + "不能为空");
    return value.length() > 1000 ? value.substring(0, 1000) : value;
  }

  private String text(Map<String, Object> source, String key, String fallback) {
    String value = Objects.toString(source.get(key), fallback);
    return value == null ? fallback : value.trim();
  }

  private int integer(Object raw, int fallback) {
    if (raw == null || String.valueOf(raw).isBlank()) return fallback;
    try { return Math.max(0, Integer.parseInt(String.valueOf(raw))); }
    catch (NumberFormatException e) { throw new IllegalArgumentException("排序必须是整数"); }
  }

  private long number(Object raw) {
    if (raw instanceof Number number) return number.longValue();
    try { return raw == null ? 0 : Long.parseLong(String.valueOf(raw)); }
    catch (NumberFormatException e) { return 0; }
  }

  private boolean booleanValue(Object raw) {
    if (raw instanceof Boolean bool) return bool;
    if (raw instanceof Number number) return number.intValue() == 1;
    String value = Objects.toString(raw, "false");
    return "1".equals(value) || "true".equalsIgnoreCase(value) || "yes".equalsIgnoreCase(value);
  }
}
