package com.aidaogou.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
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

/** Product directory used by the management console. */
@Service
public class ProductAdminService {
  private final JdbcTemplate jdbc;

  public ProductAdminService(JdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  public List<Map<String, Object>> list(String keyword, String productNo, String category, String brand, String status) {
    StringBuilder sql = new StringBuilder("select id,product_no,name,category,brand,price,original_price,stock,recommend,status,sort_order,cover_url,specs,description,selling_points,tags,updated_at from product where 1=1");
    List<Object> args = new ArrayList<>();
    if (status == null || status.isBlank()) sql.append(" and coalesce(deleted,0)=0");
    appendFilters(sql, args, keyword, productNo, category, brand, status, true);
    sql.append(" order by sort_order asc,id asc");
    try {
      return jdbc.queryForList(sql.toString(), args.toArray()).stream().map(this::publicView).toList();
    } catch (BadSqlGrammarException legacySchema) {
      StringBuilder fallback = new StringBuilder("select id,name,brand,category,price,stock,rating,cover_url,specs,description,status from product where 1=1");
      List<Object> fallbackArgs = new ArrayList<>();
      appendFilters(fallback, fallbackArgs, keyword, productNo, category, brand, status, false);
      fallback.append(" order by id asc");
      return jdbc.queryForList(fallback.toString(), fallbackArgs.toArray()).stream().map(row -> {
        row.put("product_no", productNo(row.get("id")));
        row.put("original_price", decimal(row.get("price")).multiply(new BigDecimal("1.12")).setScale(2, RoundingMode.HALF_UP));
        row.put("recommend", decimal(row.get("rating")).compareTo(new BigDecimal("4.7")) >= 0 ? 1 : 0);
        row.put("sort_order", row.getOrDefault("id", 0));
        row.put("selling_points", "");
        row.put("tags", "");
        row.put("updated_at", "");
        return publicView(row);
      }).toList();
    }
  }

  @Transactional
  public Map<String, Object> create(Map<String, Object> request) {
    String name = required(request, "name");
    String brand = required(request, "brand");
    String category = required(request, "category");
    BigDecimal price = money(request.get("price"), "售价");
    BigDecimal originalPrice = request.containsKey("originalPrice") && request.get("originalPrice") != null
        ? money(request.get("originalPrice"), "原价")
        : price.multiply(new BigDecimal("1.12")).setScale(2, RoundingMode.HALF_UP);
    int stock = integer(request.get("stock"), 0, "库存");
    int sortOrder = integer(request.get("sortOrder"), 1, "排序");
    int recommend = booleanValue(request.get("recommend")) ? 1 : 0;
    int status = booleanValue(request.getOrDefault("status", true)) ? 1 : 0;
    String coverUrl = imageValue(request, "coverUrl");
    String specs = value(request, "specs", "");
    String description = value(request, "description", "");
    String sellingPoints = value(request, "sellingPoints", "");
    String tags = value(request, "tags", "");
    String no = value(request, "productNo", "");
    if (no.isBlank()) no = nextProductNo();
    if (existsByProductNo(no, null)) throw new IllegalArgumentException("商品编号已存在");
    try {
      jdbc.update("insert into product(product_no,name,brand,category,price,original_price,stock,recommend,status,sort_order,cover_url,specs,description,selling_points,tags) values(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)", no, name, brand, category, price, originalPrice, stock, recommend, status, sortOrder, coverUrl, specs, description, sellingPoints, tags);
    } catch (BadSqlGrammarException legacySchema) {
      jdbc.update("insert into product(name,brand,category,price,stock,cover_url,specs,description,status) values(?,?,?,?,?,?,?,?,?)", name, brand, category, price, stock, coverUrl, specs, description, status);
    }
    Long id = jdbc.queryForObject("select id from product where name=? order by id desc limit 1", Long.class, name);
    if (id == null) throw new IllegalStateException("商品保存后无法读取记录");
    syncGallery(id, request);
    return get(id);
  }

  @Transactional
  public Map<String, Object> update(long id, Map<String, Object> request) {
    String name = required(request, "name");
    String brand = required(request, "brand");
    String category = required(request, "category");
    BigDecimal price = money(request.get("price"), "售价");
    BigDecimal originalPrice = request.containsKey("originalPrice") && request.get("originalPrice") != null
        ? money(request.get("originalPrice"), "原价")
        : price.multiply(new BigDecimal("1.12")).setScale(2, RoundingMode.HALF_UP);
    int stock = integer(request.get("stock"), 0, "库存");
    int sortOrder = integer(request.get("sortOrder"), 1, "排序");
    int recommend = booleanValue(request.get("recommend")) ? 1 : 0;
    int status = booleanValue(request.getOrDefault("status", true)) ? 1 : 0;
    String coverUrl = imageValue(request, "coverUrl");
    String specs = value(request, "specs", "");
    String description = value(request, "description", "");
    String sellingPoints = value(request, "sellingPoints", "");
    String tags = value(request, "tags", "");
    String no = value(request, "productNo", productNo(id));
    if (existsByProductNo(no, id)) throw new IllegalArgumentException("商品编号已存在");
    try {
      jdbc.update("update product set product_no=?,name=?,brand=?,category=?,price=?,original_price=?,stock=?,recommend=?,status=?,sort_order=?,cover_url=?,specs=?,description=?,selling_points=?,tags=? where id=?", no, name, brand, category, price, originalPrice, stock, recommend, status, sortOrder, coverUrl, specs, description, sellingPoints, tags, id);
    } catch (BadSqlGrammarException legacySchema) {
      jdbc.update("update product set name=?,brand=?,category=?,price=?,stock=?,cover_url=?,specs=?,description=?,status=? where id=?", name, brand, category, price, stock, coverUrl, specs, description, status, id);
    }
    syncGallery(id, request);
    return get(id);
  }

  @Transactional
  public void disable(long id) {
    try {
      int updated = jdbc.update("update product set status=0,deleted=1 where id=?", id);
      if (updated == 0) throw new IllegalArgumentException("商品不存在");
    } catch (BadSqlGrammarException legacySchema) {
      int updated = jdbc.update("update product set status=0 where id=?", id);
      if (updated == 0) throw new IllegalArgumentException("商品不存在");
    }
  }

  private Map<String, Object> get(long id) {
    try {
      List<Map<String, Object>> rows = jdbc.queryForList("select id,product_no,name,category,brand,price,original_price,stock,recommend,status,sort_order,cover_url,specs,description,selling_points,tags,updated_at from product where id=?", id);
      if (rows.isEmpty()) throw new IllegalArgumentException("商品不存在");
      return publicView(rows.get(0));
    } catch (BadSqlGrammarException legacySchema) {
      List<Map<String, Object>> rows = jdbc.queryForList("select id,name,brand,category,price,stock,rating,cover_url,specs,description,status from product where id=?", id);
      if (rows.isEmpty()) throw new IllegalArgumentException("商品不存在");
      Map<String, Object> row = rows.get(0);
      row.put("product_no", productNo(row.get("id")));
      row.put("original_price", decimal(row.get("price")).multiply(new BigDecimal("1.12")).setScale(2, RoundingMode.HALF_UP));
      row.put("recommend", decimal(row.get("rating")).compareTo(new BigDecimal("4.7")) >= 0 ? 1 : 0);
      row.put("sort_order", row.getOrDefault("id", 0));
      row.put("selling_points", "");
      row.put("tags", "");
      row.put("updated_at", "");
      return publicView(row);
    }
  }

  private void appendFilters(StringBuilder sql, List<Object> args, String keyword, String productNo, String category, String brand, String status, boolean modern) {
    if (keyword != null && !keyword.isBlank()) {
      sql.append(" and (name like ? or coalesce(brand,'') like ?)");
      String value = "%" + keyword.trim() + "%";
      args.add(value); args.add(value);
    }
    if (productNo != null && !productNo.isBlank()) {
      sql.append(modern ? " and product_no like ?" : " and cast(id as char) like ?");
      args.add("%" + productNo.trim() + "%");
    }
    if (category != null && !category.isBlank()) { sql.append(" and category=?"); args.add(category); }
    if (brand != null && !brand.isBlank()) { sql.append(" and brand=?"); args.add(brand); }
    if (status != null && !status.isBlank()) { sql.append(" and status=?"); args.add("1".equals(status) ? 1 : 0); }
  }

  private Map<String, Object> publicView(Map<String, Object> row) {
    Map<String, Object> view = new LinkedHashMap<>();
    long id = number(row.get("id"), 0);
    BigDecimal price = decimal(row.get("price"));
    BigDecimal originalPrice = row.get("original_price") == null ? price.multiply(new BigDecimal("1.12")).setScale(2, RoundingMode.HALF_UP) : decimal(row.get("original_price"));
    view.put("id", id);
    view.put("productNo", Objects.toString(row.get("product_no"), productNo(id)));
    view.put("name", row.get("name"));
    view.put("brand", row.getOrDefault("brand", ""));
    view.put("category", row.getOrDefault("category", ""));
    view.put("price", price);
    view.put("originalPrice", originalPrice);
    view.put("stock", (int) number(row.get("stock"), 0));
    view.put("recommend", booleanValue(row.getOrDefault("recommend", false)));
    view.put("status", booleanValue(row.getOrDefault("status", true)));
    view.put("sortOrder", (int) number(row.getOrDefault("sort_order", id), id));
    view.put("coverUrl", row.getOrDefault("cover_url", ""));
    view.put("specs", row.getOrDefault("specs", ""));
    view.put("description", row.getOrDefault("description", ""));
    view.put("sellingPoints", row.getOrDefault("selling_points", ""));
    view.put("tags", row.getOrDefault("tags", ""));
    view.put("galleryUrls", galleryUrls(id, row.get("cover_url")));
    view.put("updatedAt", String.valueOf(row.getOrDefault("updated_at", "")));
    return view;
  }

  private List<String> galleryUrls(long productId, Object cover) {
    List<String> urls = new ArrayList<>();
    try {
      jdbc.queryForList("select url from product_image where product_id=? order by sort_order asc,id asc", productId).forEach(row -> {
        String url = Objects.toString(row.get("url"), "").trim();
        if (!url.isBlank()) urls.add(url);
      });
    } catch (BadSqlGrammarException ignored) {
      // Older databases may not have the gallery table yet.
    }
    String coverUrl = Objects.toString(cover, "").trim();
    if (urls.isEmpty() && !coverUrl.isBlank()) urls.add(coverUrl);
    return urls;
  }

  private void syncGallery(long productId, Map<String, Object> request) {
    Object raw = request.get("galleryUrls");
    if (!(raw instanceof List<?> list)) return;
    try {
      jdbc.update("delete from product_image where product_id=?", productId);
      int sortOrder = 0;
      for (Object item : list) {
        String url = Objects.toString(item, "").trim();
        if (url.isBlank() || url.length() > 500) continue;
        jdbc.update("insert into product_image(product_id,url,sort_order) values(?,?,?)", productId, url, sortOrder++);
      }
    } catch (BadSqlGrammarException ignored) {
      // Keep product CRUD compatible with a legacy schema without product_image.
    }
  }

  private boolean existsByProductNo(String no, Long exceptId) {
    try {
      String sql = "select count(*) from product where product_no=?" + (exceptId == null ? "" : " and id<>?");
      Number count = exceptId == null ? jdbc.queryForObject(sql, Number.class, no) : jdbc.queryForObject(sql, Number.class, no, exceptId);
      return count != null && count.longValue() > 0;
    } catch (BadSqlGrammarException legacySchema) {
      return false;
    }
  }

  private String nextProductNo() {
    return "SP" + System.currentTimeMillis();
  }

  private String productNo(Object raw) {
    return productNo(number(raw, 0));
  }

  private String productNo(long id) {
    return String.format(Locale.ROOT, "SP20260626%04d", id);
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

  private String imageValue(Map<String, Object> request, String key) {
    String value = value(request, key, "");
    return value.length() <= 500 ? value : "";
  }

  private BigDecimal money(Object raw, String label) {
    try {
      BigDecimal value = new BigDecimal(String.valueOf(raw));
      if (value.compareTo(BigDecimal.ZERO) < 0) throw new IllegalArgumentException(label + "不能小于 0");
      return value.setScale(2, RoundingMode.HALF_UP);
    } catch (NumberFormatException e) {
      throw new IllegalArgumentException(label + "格式不正确");
    }
  }

  private int integer(Object raw, int fallback, String label) {
    if (raw == null || String.valueOf(raw).isBlank()) return fallback;
    try {
      int value = Integer.parseInt(String.valueOf(raw));
      if (value < 0) throw new IllegalArgumentException(label + "不能小于 0");
      return value;
    } catch (NumberFormatException e) {
      throw new IllegalArgumentException(label + "必须是整数");
    }
  }

  private BigDecimal decimal(Object raw) {
    if (raw == null || String.valueOf(raw).isBlank()) return BigDecimal.ZERO;
    try { return new BigDecimal(String.valueOf(raw)); }
    catch (NumberFormatException e) { return BigDecimal.ZERO; }
  }

  private long number(Object raw, long fallback) {
    if (raw instanceof Number number) return number.longValue();
    try { return raw == null ? fallback : Long.parseLong(String.valueOf(raw)); }
    catch (NumberFormatException e) { return fallback; }
  }

  private boolean booleanValue(Object raw) {
    if (raw instanceof Boolean bool) return bool;
    if (raw instanceof Number number) return number.intValue() == 1;
    String value = Objects.toString(raw, "false");
    return "1".equals(value) || "true".equalsIgnoreCase(value) || "yes".equalsIgnoreCase(value);
  }
}
