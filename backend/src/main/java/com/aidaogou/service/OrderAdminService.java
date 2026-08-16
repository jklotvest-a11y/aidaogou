package com.aidaogou.service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

import org.springframework.jdbc.BadSqlGrammarException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

/**
 * Read-only order directory for the manager console.
 * Checkout writes the transaction; this service exposes the persisted snapshot
 * without letting the AI layer invent price, stock or payment status.
 */
@Service
public class OrderAdminService {
  private final JdbcTemplate jdbc;

  public OrderAdminService(JdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  public List<Map<String, Object>> list(String orderNo, String phone, String status) {
    StringBuilder sql = new StringBuilder(baseQuery());
    List<Object> args = new ArrayList<>();
    if (orderNo != null && !orderNo.isBlank()) {
      sql.append(" and lower(o.order_no) like ?");
      args.add("%" + orderNo.trim().toLowerCase(Locale.ROOT) + "%");
    }
    if (phone != null && !phone.isBlank()) {
      sql.append(" and (coalesce(u.phone,'') like ? or coalesce(json_unquote(json_extract(o.address_snapshot,'$.phone')),'') like ?)");
      String value = "%" + phone.trim() + "%";
      args.add(value);
      args.add(value);
    }
    if (status != null && !status.isBlank()) {
      sql.append(" and o.status=?");
      args.add(status.trim().toUpperCase(Locale.ROOT));
    }
    sql.append(" order by o.created_at desc,o.id desc");
    try {
      return jdbc.queryForList(sql.toString(), args.toArray()).stream().map(this::publicView).toList();
    } catch (BadSqlGrammarException legacySchema) {
      // Keep a pre-order-migration database usable; the frontend will show its
      // local sample until migration-order-management.sql has been applied.
      return List.of();
    }
  }

  public Map<String, Object> get(long id) {
    List<Map<String, Object>> rows = jdbc.queryForList(baseQuery() + " and o.id=?", id);
    if (rows.isEmpty()) throw new IllegalArgumentException("订单不存在");
    Map<String, Object> result = publicView(rows.get(0));
    List<Map<String, Object>> items = jdbc.queryForList(
        "select id,product_id,product_name,price_snapshot,quantity,product_snapshot from order_item where order_id=? order by id asc", id);
    result.put("items", items.stream().map(this::itemView).toList());
    return result;
  }

  private String baseQuery() {
    return """
      select o.id,o.order_no,o.user_id,o.total_amount,o.paid_amount,o.status,o.paid_at,o.created_at,
             coalesce(u.nickname,u.username,'商城用户') as username,
             coalesce(json_unquote(json_extract(o.address_snapshot,'$.receiver')),'商城用户') as receiver,
             coalesce(json_unquote(json_extract(o.address_snapshot,'$.phone')),u.phone,'') as phone,
             coalesce(nullif(trim(concat_ws(' ',
               json_unquote(json_extract(o.address_snapshot,'$.province')),
               json_unquote(json_extract(o.address_snapshot,'$.city')),
               json_unquote(json_extract(o.address_snapshot,'$.district')),
               json_unquote(json_extract(o.address_snapshot,'$.detail')))),''),'—') as address,
             (select coalesce(sum(oi.quantity),0) from order_item oi where oi.order_id=o.id) as item_count
      from orders o
      left join sys_user u on u.id=o.user_id
      where 1=1
      """;
  }

  private Map<String, Object> publicView(Map<String, Object> row) {
    Map<String, Object> view = new LinkedHashMap<>();
    String status = Objects.toString(row.get("status"), "PENDING_PAYMENT");
    view.put("id", row.get("id"));
    view.put("orderNo", row.get("order_no"));
    view.put("userId", row.get("user_id"));
    view.put("username", Objects.toString(row.get("username"), "商城用户"));
    view.put("totalAmount", decimal(row.get("total_amount")));
    view.put("paidAmount", decimal(row.get("paid_amount")));
    view.put("itemCount", number(row.get("item_count")));
    view.put("status", status);
    view.put("statusLabel", statusLabel(status));
    view.put("receiver", Objects.toString(row.get("receiver"), "商城用户"));
    view.put("phone", Objects.toString(row.get("phone"), "—"));
    view.put("address", Objects.toString(row.get("address"), "—"));
    view.put("paidAt", Objects.toString(row.get("paid_at"), ""));
    view.put("createdAt", Objects.toString(row.get("created_at"), ""));
    return view;
  }

  private Map<String, Object> itemView(Map<String, Object> row) {
    Map<String, Object> view = new LinkedHashMap<>();
    BigDecimal price = decimal(row.get("price_snapshot"));
    int quantity = number(row.get("quantity"));
    view.put("id", row.get("id"));
    view.put("productId", row.get("product_id"));
    view.put("productName", Objects.toString(row.get("product_name"), "商品"));
    view.put("price", price);
    view.put("quantity", quantity);
    view.put("subtotal", price.multiply(BigDecimal.valueOf(quantity)));
    return view;
  }

  private int number(Object value) {
    return value instanceof Number number ? number.intValue() : Integer.parseInt(Objects.toString(value, "0"));
  }

  private BigDecimal decimal(Object value) {
    if (value instanceof BigDecimal decimal) return decimal;
    try {
      return new BigDecimal(Objects.toString(value, "0"));
    } catch (NumberFormatException ignored) {
      return BigDecimal.ZERO;
    }
  }

  private String statusLabel(String status) {
    return switch (status) {
      case "PENDING_PAYMENT" -> "待付款";
      case "PAID" -> "待发货";
      case "SHIPPED" -> "运输中";
      case "COMPLETED" -> "已完成";
      case "CANCELLED" -> "已取消";
      default -> status;
    };
  }
}
