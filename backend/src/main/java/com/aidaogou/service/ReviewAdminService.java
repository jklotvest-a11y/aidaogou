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

/** Review moderation directory used by the admin console and AI analysis jobs. */
@Service
public class ReviewAdminService {
  private final JdbcTemplate jdbc;

  public ReviewAdminService(JdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  public List<Map<String, Object>> list(String productName, String orderNo, String score, String status) {
    StringBuilder sql = new StringBuilder(baseQuery());
    List<Object> args = new ArrayList<>();
    if (productName != null && !productName.isBlank()) {
      sql.append(" and coalesce(p.name,'') like ?");
      args.add("%" + productName.trim() + "%");
    }
    if (orderNo != null && !orderNo.isBlank()) {
      sql.append(" and lower(coalesce(o.order_no,'')) like ?");
      args.add("%" + orderNo.trim().toLowerCase(Locale.ROOT) + "%");
    }
    if (score != null && !score.isBlank()) {
      sql.append(" and r.score=?");
      args.add(Integer.parseInt(score.trim()));
    }
    if (status != null && !status.isBlank() && !"PENDING".equalsIgnoreCase(status)) {
      sql.append(" and r.status=?");
      args.add(Integer.parseInt(status));
    }
    sql.append(" order by r.created_at desc,r.id desc");
    try {
      return jdbc.queryForList(sql.toString(), args.toArray()).stream().map(this::publicView).toList();
    } catch (BadSqlGrammarException legacySchema) {
      return List.of();
    }
  }

  public Map<String, Object> get(long id) {
    List<Map<String, Object>> rows = jdbc.queryForList(baseQuery() + " and r.id=?", id);
    if (rows.isEmpty()) throw new IllegalArgumentException("评价不存在");
    return publicView(rows.get(0));
  }

  @Transactional
  public Map<String, Object> updateStatus(long id, Object rawStatus) {
    int status;
    try {
      status = Integer.parseInt(Objects.toString(rawStatus, "1"));
    } catch (NumberFormatException error) {
      throw new IllegalArgumentException("评价状态不正确");
    }
    if (status != 0 && status != 1) throw new IllegalArgumentException("评价状态只能是 0 或 1");
    if (jdbc.update("update product_review set status=? where id=?", status, id) == 0) throw new IllegalArgumentException("评价不存在");
    return get(id);
  }

  private String baseQuery() {
    return """
      select r.id,r.order_item_id,r.user_id,r.product_id,r.score,r.content,r.status,r.created_at,
             coalesce(o.order_no,'—') as order_no,
             coalesce(u.nickname,u.username,'商城用户') as username,
             coalesce(p.product_no,'—') as product_no,
             coalesce(p.name,'商品') as product_name,
             coalesce(p.cover_url,'') as product_image
      from product_review r
      left join order_item oi on oi.id=r.order_item_id
      left join orders o on o.id=oi.order_id
      left join sys_user u on u.id=r.user_id
      left join product p on p.id=r.product_id
      where 1=1
      """;
  }

  private Map<String, Object> publicView(Map<String, Object> row) {
    Map<String, Object> view = new LinkedHashMap<>();
    int status = number(row.get("status"));
    view.put("id", row.get("id"));
    view.put("orderItemId", row.get("order_item_id"));
    view.put("userId", row.get("user_id"));
    view.put("productId", row.get("product_id"));
    view.put("productNo", row.get("product_no"));
    view.put("productName", row.get("product_name"));
    view.put("productImage", row.getOrDefault("product_image", ""));
    view.put("orderNo", row.get("order_no"));
    view.put("username", row.get("username"));
    view.put("score", number(row.get("score")));
    view.put("content", Objects.toString(row.get("content"), ""));
    view.put("status", status == 1);
    view.put("statusLabel", status == 1 ? "已通过" : "已隐藏");
    view.put("createdAt", Objects.toString(row.get("created_at"), ""));
    return view;
  }

  private int number(Object value) {
    return value instanceof Number number ? number.intValue() : Integer.parseInt(Objects.toString(value, "0"));
  }
}
