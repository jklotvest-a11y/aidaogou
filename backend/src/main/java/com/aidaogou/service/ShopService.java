package com.aidaogou.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Database-backed customer storefront operations. */
@Service
public class ShopService {
  private static final DateTimeFormatter ORDER_TIME = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
  private final JdbcTemplate jdbc;
  private final SecureRandom random = new SecureRandom();

  public ShopService(JdbcTemplate jdbc) { this.jdbc = jdbc; }

  public List<Map<String, Object>> products(String keyword, String category, String brand) {
    StringBuilder sql = new StringBuilder("select id,product_no,name,brand,category,price,original_price,stock,rating,cover_url,specs,description,selling_points,tags from product where status=1 and deleted=0");
    List<Object> args = new ArrayList<>();
    if (present(keyword)) { String value = "%" + keyword.trim() + "%"; sql.append(" and (name like ? or coalesce(brand,'') like ? or coalesce(specs,'') like ? or coalesce(tags,'') like ?)"); args.add(value); args.add(value); args.add(value); args.add(value); }
    if (present(category)) { sql.append(" and category=?"); args.add(category.trim()); }
    if (present(brand)) { sql.append(" and brand=?"); args.add(brand.trim()); }
    sql.append(" order by recommend desc,sort_order asc,id asc");
    return jdbc.queryForList(sql.toString(), args.toArray()).stream().map(this::productView).toList();
  }

  public Map<String, Object> product(long id) {
    List<Map<String, Object>> rows = jdbc.queryForList("select id,product_no,name,brand,category,price,original_price,stock,rating,cover_url,specs,description,selling_points,tags from product where id=? and status=1 and deleted=0", id);
    if (rows.isEmpty()) throw new IllegalArgumentException("商品不存在或已下架");
    Map<String, Object> product = productView(rows.get(0));
    product.put("galleryUrls", jdbc.queryForList("select url from product_image where product_id=? order by sort_order,id", id).stream().map(row -> String.valueOf(row.get("url"))).toList());
    product.put("params", jdbc.queryForList("select group_name,param_name,param_value,is_core from product_param where product_id=? order by sort_order,id", id));
    return product;
  }

  public List<Map<String, Object>> favorites() {
    long userId = currentUserId();
    return jdbc.queryForList("select p.id,p.product_no,p.name,p.brand,p.category,p.price,p.original_price,p.stock,p.rating,p.cover_url,p.specs,p.description,p.selling_points,p.tags from favorite f join product p on p.id=f.product_id where f.user_id=? and p.status=1 and p.deleted=0 order by f.created_at desc", userId).stream().map(this::productView).toList();
  }

  @Transactional
  public Map<String, Object> toggleFavorite(long productId) {
    long userId = currentUserId();
    ensureProduct(productId);
    Integer exists = jdbc.queryForObject("select count(*) from favorite where user_id=? and product_id=?", Integer.class, userId, productId);
    if (exists != null && exists > 0) { jdbc.update("delete from favorite where user_id=? and product_id=?", userId, productId); return Map.of("productId", productId, "favorite", false); }
    jdbc.update("insert into favorite(user_id,product_id) values(?,?)", userId, productId);
    return Map.of("productId", productId, "favorite", true);
  }

  public List<Map<String, Object>> cart() {
    return cartFor(currentUserId());
  }

  @Transactional
  public List<Map<String, Object>> addCart(long productId, int quantity) {
    long userId = currentUserId();
    Map<String, Object> product = ensureProduct(productId);
    int stock = integer(product.get("stock"));
    if (stock < 1) throw new IllegalStateException("商品库存不足");
    int safeQuantity = Math.max(1, Math.min(quantity, stock));
    int updated = jdbc.update("update cart_item set quantity=least(quantity+?,?),selected=1 where user_id=? and product_id=? and sku_id is null", safeQuantity, stock, userId, productId);
    if (updated == 0) jdbc.update("insert into cart_item(user_id,product_id,sku_id,quantity,selected) values(?,?,null,?,1)", userId, productId, safeQuantity);
    return cartFor(userId);
  }

  @Transactional
  public List<Map<String, Object>> updateCart(long productId, int quantity, boolean selected) {
    long userId = currentUserId();
    Map<String, Object> product = ensureProduct(productId);
    int safeQuantity = Math.max(1, Math.min(quantity, Math.max(1, integer(product.get("stock")))));
    int updated = jdbc.update("update cart_item set quantity=?,selected=? where user_id=? and product_id=? and sku_id is null", safeQuantity, selected ? 1 : 0, userId, productId);
    if (updated == 0) throw new IllegalArgumentException("购物车中没有该商品");
    return cartFor(userId);
  }

  @Transactional
  public void removeCart(long productId) { jdbc.update("delete from cart_item where user_id=? and product_id=? and sku_id is null", currentUserId(), productId); }

  public Map<String, Object> wallet() {
    long userId = currentUserId();
    BigDecimal balance = jdbc.queryForObject("select balance from wallet where user_id=?", BigDecimal.class, userId);
    List<Map<String, Object>> transactions = jdbc.queryForList("select id,type,amount,balance_after,reference_no,remark,created_at from wallet_transaction where user_id=? order by id desc limit 100", userId).stream().map(row -> {
      Map<String, Object> view = new LinkedHashMap<>();
      view.put("id", row.get("reference_no") == null ? "TX" + row.get("id") : row.get("reference_no"));
      view.put("type", "RECHARGE".equals(row.get("type")) ? "充值" : "支付"); view.put("amount", row.get("amount")); view.put("balanceAfter", row.get("balance_after")); view.put("remark", row.get("remark")); view.put("createdAt", String.valueOf(row.get("created_at"))); return view;
    }).toList();
    return Map.of("balance", balance == null ? BigDecimal.ZERO : balance, "transactions", transactions);
  }

  @Transactional
  public Map<String, Object> recharge(BigDecimal amount) {
    if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) throw new IllegalArgumentException("充值金额必须大于 0");
    long userId = currentUserId(); String reference = "RC" + LocalDateTime.now().format(ORDER_TIME) + (100 + random.nextInt(900));
    jdbc.update("insert into wallet(user_id,balance) values(?,0) on duplicate key update user_id=user_id", userId);
    jdbc.update("update wallet set balance=balance+?,version=version+1 where user_id=?", amount.setScale(2, RoundingMode.HALF_UP), userId);
    BigDecimal balance = jdbc.queryForObject("select balance from wallet where user_id=?", BigDecimal.class, userId);
    jdbc.update("insert into wallet_transaction(user_id,type,amount,balance_after,reference_no,remark) values(?,?,?,?,?,?)", userId, "RECHARGE", amount, balance, reference, "测试环境钱包充值");
    return Map.of("balance", balance, "referenceNo", reference);
  }

  @Transactional
  public Map<String, Object> checkout(List<Long> productIds, Map<String, Object> address) {
    long userId = currentUserId();
    List<Map<String, Object>> items = productIds == null || productIds.isEmpty() ? selectedCartFor(userId) : cartForProducts(userId, productIds);
    if (items.isEmpty()) throw new IllegalArgumentException("请先选择需要结算的商品");
    BigDecimal total = items.stream().map(item -> money(item.get("price")).multiply(BigDecimal.valueOf(integer(item.get("qty"))))).reduce(BigDecimal.ZERO, BigDecimal::add);
    for (Map<String, Object> item : items) if (jdbc.update("update product set stock=stock-? where id=? and stock>=?", integer(item.get("qty")), item.get("id"), integer(item.get("qty"))) == 0) throw new IllegalStateException(item.get("name") + " 库存不足，请刷新购物车后重试");
    if (jdbc.update("update wallet set balance=balance-?,version=version+1 where user_id=? and balance>=?", total, userId, total) == 0) throw new IllegalStateException("钱包余额不足，请先充值");
    String orderNo = "OD" + LocalDateTime.now().format(ORDER_TIME) + (100 + random.nextInt(900));
    String addressJson = jsonAddress(address);
    jdbc.update("insert into orders(order_no,user_id,total_amount,paid_amount,status,address_snapshot,paid_at) values(?,?,?,?,?,?,now())", orderNo, userId, total, total, "COMPLETED", addressJson);
    Long orderId = jdbc.queryForObject("select id from orders where order_no=?", Long.class, orderNo);
    for (Map<String, Object> item : items) jdbc.update("insert into order_item(order_id,product_id,product_name,price_snapshot,quantity,product_snapshot) values(?,?,?,?,?,?)", orderId, item.get("id"), item.get("name"), item.get("price"), item.get("qty"), "{}");
    List<Long> ids = items.stream().map(item -> ((Number) item.get("id")).longValue()).toList();
    jdbc.update("delete from cart_item where user_id=? and product_id in (" + placeholders(ids.size()) + ")", withUser(userId, ids));
    BigDecimal balance = jdbc.queryForObject("select balance from wallet where user_id=?", BigDecimal.class, userId);
    jdbc.update("insert into wallet_transaction(user_id,type,amount,balance_after,reference_no,remark) values(?,?,?,?,?,?)", userId, "PAYMENT", total.negate(), balance, orderNo, "订单余额支付");
    return Map.of("orderNo", orderNo, "total", total, "status", "COMPLETED", "walletBalance", balance);
  }

  public List<Map<String, Object>> orders() {
    long userId = currentUserId();
    return jdbc.queryForList("select id,order_no,total_amount,status,address_snapshot,created_at from orders where user_id=? order by id desc", userId).stream().map(order -> orderView(order, userId)).toList();
  }

  public Map<String, Object> profile() {
    long userId = currentUserId();
    List<Map<String, Object>> rows = jdbc.queryForList("select username,nickname,phone,email from sys_user where id=?", userId);
    if (rows.isEmpty()) throw new IllegalStateException("账号不存在");
    Map<String, Object> row = rows.get(0);
    return Map.of("account", row.get("username"), "name", Objects.toString(row.get("nickname"), ""), "phone", Objects.toString(row.get("phone"), ""), "email", Objects.toString(row.get("email"), ""));
  }

  @Transactional
  public Map<String, Object> updateProfile(Map<String, Object> body) {
    long userId = currentUserId();
    String name = Objects.toString(body.get("name"), "").trim();
    if (name.isBlank()) throw new IllegalArgumentException("姓名不能为空");
    jdbc.update("update sys_user set nickname=?,phone=?,email=? where id=?", name, Objects.toString(body.get("phone"), "").trim(), Objects.toString(body.get("email"), "").trim(), userId);
    return profile();
  }

  public List<Map<String, Object>> addresses() {
    return jdbc.queryForList("select id,receiver,phone,detail,is_default from user_address where user_id=? order by is_default desc,id desc", currentUserId()).stream().map(row -> {
      Map<String, Object> view = new LinkedHashMap<>(); view.put("id", row.get("id")); view.put("receiver", row.get("receiver")); view.put("phone", row.get("phone")); view.put("address", Objects.toString(row.get("detail"), "")); view.put("postalCode", ""); view.put("isDefault", integer(row.get("is_default")) == 1); return view;
    }).toList();
  }

  @Transactional
  public Map<String, Object> saveAddress(Long id, Map<String, Object> body) {
    long userId = currentUserId(); String receiver = Objects.toString(body.get("receiver"), "").trim(); String phone = Objects.toString(body.get("phone"), "").trim(); String address = Objects.toString(body.get("address"), "").trim();
    if (receiver.isBlank() || phone.isBlank() || address.isBlank()) throw new IllegalArgumentException("请填写收货人、联系电话和详细地址");
    boolean isDefault = Boolean.parseBoolean(String.valueOf(body.getOrDefault("isDefault", false)));
    if (isDefault) jdbc.update("update user_address set is_default=0 where user_id=?", userId);
    if (id == null) { jdbc.update("insert into user_address(user_id,receiver,phone,detail,is_default) values(?,?,?,?,?)", userId, receiver, phone, address, isDefault ? 1 : 0); id = jdbc.queryForObject("select last_insert_id()", Long.class); }
    else { int updated = jdbc.update("update user_address set receiver=?,phone=?,detail=?,is_default=? where id=? and user_id=?", receiver, phone, address, isDefault ? 1 : 0, id, userId); if (updated == 0) throw new IllegalArgumentException("收货地址不存在"); }
    if (addresses().stream().noneMatch(item -> Boolean.TRUE.equals(item.get("isDefault")))) jdbc.update("update user_address set is_default=1 where user_id=? order by id asc limit 1", userId);
    long savedId = id;
    return addresses().stream().filter(item -> ((Number)item.get("id")).longValue() == savedId).findFirst().orElseThrow();
  }

  @Transactional
  public void deleteAddress(long id) { jdbc.update("delete from user_address where id=? and user_id=?", id, currentUserId()); }

  @Transactional
  public void review(long orderItemId, int score, String content, String images) {
    long userId = currentUserId();
    List<Map<String, Object>> item = jdbc.queryForList("select oi.id,oi.product_id from order_item oi join orders o on o.id=oi.order_id where oi.id=? and o.user_id=?", orderItemId, userId);
    if (item.isEmpty()) throw new IllegalArgumentException("订单商品不存在");
    if (score < 1 || score > 5) throw new IllegalArgumentException("评分应在 1 到 5 之间");
    Map<String, Object> value = item.get(0);
    jdbc.update("insert into product_review(order_item_id,user_id,product_id,score,content,images_json,status) values(?,?,?,?,?,?,1)", orderItemId, userId, value.get("product_id"), score, Objects.requireNonNullElse(content, ""), "[\"" + Objects.requireNonNullElse(images, "").replace("\"", "\\\"") + "\"]");
  }

  public long currentUserId() {
    Authentication auth = SecurityContextHolder.getContext().getAuthentication();
    if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getName())) throw new IllegalStateException("请先登录");
    Long id = jdbc.queryForObject("select id from sys_user where username=? and status=1 and deleted=0", Long.class, auth.getName());
    if (id == null) throw new IllegalStateException("登录已失效，请重新登录");
    return id;
  }

  private List<Map<String, Object>> cartFor(long userId) { return jdbc.queryForList("select ci.id cart_item_id,ci.quantity,ci.selected,p.id,p.product_no,p.name,p.brand,p.category,p.price,p.original_price,p.stock,p.rating,p.cover_url,p.specs,p.description,p.selling_points,p.tags from cart_item ci join product p on p.id=ci.product_id where ci.user_id=? and p.status=1 and p.deleted=0 order by ci.updated_at desc", userId).stream().map(row -> { Map<String,Object> view = productView(row); view.put("cartItemId", row.get("cart_item_id")); view.put("qty", row.get("quantity")); view.put("selected", integer(row.get("selected")) == 1); return view; }).toList(); }
  private List<Map<String, Object>> selectedCartFor(long userId) { return cartFor(userId).stream().filter(item -> Boolean.TRUE.equals(item.get("selected"))).toList(); }
  private List<Map<String, Object>> cartForProducts(long userId, List<Long> ids) { return cartFor(userId).stream().filter(item -> ids.contains(((Number) item.get("id")).longValue())).toList(); }
  private Map<String, Object> ensureProduct(long id) { return product(id); }
  private Map<String, Object> orderView(Map<String, Object> order, long userId) {
    long orderId = ((Number) order.get("id")).longValue(); List<Map<String,Object>> itemRows = jdbc.queryForList("select oi.id order_item_id,oi.product_id,oi.product_name,oi.price_snapshot,oi.quantity,p.product_no,p.cover_url,p.brand,p.category,p.stock,p.rating,p.specs,p.description from order_item oi left join product p on p.id=oi.product_id where oi.order_id=?", orderId);
    List<Map<String,Object>> items = itemRows.stream().map(row -> { Map<String,Object> view = new LinkedHashMap<>(); view.put("id", row.get("product_id")); view.put("orderItemId", row.get("order_item_id")); view.put("productNo", row.get("product_no")); view.put("name", row.get("product_name")); view.put("price", row.get("price_snapshot")); view.put("qty", row.get("quantity")); view.put("cover", row.get("cover_url")); view.put("imageUrl", row.get("cover_url")); view.put("reviewed", jdbc.queryForObject("select count(*) from product_review where order_item_id=?", Integer.class, row.get("order_item_id")) > 0); return view; }).toList();
    Map<String,Object> view = new LinkedHashMap<>(); view.put("id", orderId); view.put("orderNo", order.get("order_no")); view.put("status", order.get("status")); view.put("createdAt", String.valueOf(order.get("created_at"))); view.put("total", order.get("total_amount")); view.put("totalQty", items.stream().mapToInt(item -> integer(item.get("qty"))).sum()); view.put("items", items); view.putAll(parseAddress(String.valueOf(order.get("address_snapshot")))); return view;
  }
  private Map<String, Object> productView(Map<String, Object> row) { Map<String,Object> view = new LinkedHashMap<>(); String cover = Objects.toString(row.get("cover_url"), ""); view.put("id", row.get("id")); view.put("productNo", Objects.toString(row.get("product_no"), "SP" + row.get("id"))); view.put("name", row.get("name")); view.put("brand", Objects.toString(row.get("brand"), "")); view.put("category", Objects.toString(row.get("category"), "")); view.put("price", money(row.get("price"))); view.put("originalPrice", row.get("original_price") == null ? money(row.get("price")) : money(row.get("original_price"))); view.put("stock", integer(row.get("stock"))); view.put("rating", row.get("rating") == null ? BigDecimal.ZERO : money(row.get("rating"))); view.put("cover", cover); view.put("imageUrl", cover); view.put("specs", Objects.toString(row.get("specs"), "")); view.put("description", Objects.toString(row.get("description"), "")); view.put("desc", Objects.toString(row.get("description"), "")); view.put("sellingPoints", Objects.toString(row.get("selling_points"), "")); String tags = Objects.toString(row.get("tags"), ""); view.put("tag", tags.isBlank() ? "精选" : tags.split(",")[0]); view.put("sourcePlatform", "商城"); return view; }
  private String jsonAddress(Map<String,Object> address) { return "{\"receiver\":\"" + escape(address.get("receiver")) + "\",\"phone\":\"" + escape(address.get("phone")) + "\",\"address\":\"" + escape(address.get("address")) + "\"}"; }
  private Map<String,Object> parseAddress(String raw) { Map<String,Object> view = new LinkedHashMap<>(); for (String field : List.of("receiver", "phone", "address")) { String marker = "\"" + field + "\":\""; int start = raw.indexOf(marker); view.put(field, start < 0 ? "" : raw.substring(start + marker.length(), raw.indexOf('"', start + marker.length())).replace("\\\"", "\"")); } return view; }
  private Object[] withUser(long userId, List<Long> ids) { Object[] args = new Object[ids.size() + 1]; args[0] = userId; for (int i=0;i<ids.size();i++) args[i+1]=ids.get(i); return args; }
  private String placeholders(int size) { return java.util.Collections.nCopies(size, "?").stream().collect(Collectors.joining(",")); }
  private boolean present(String value) { return value != null && !value.isBlank(); }
  private int integer(Object value) { return value instanceof Number n ? n.intValue() : Integer.parseInt(Objects.toString(value, "0")); }
  private BigDecimal money(Object value) { return value instanceof BigDecimal b ? b : new BigDecimal(Objects.toString(value, "0")); }
  private String escape(Object value) { return Objects.toString(value, "").replace("\\", "\\\\").replace("\"", "\\\""); }
}
