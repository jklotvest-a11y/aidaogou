package com.aidaogou.service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.BadSqlGrammarException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Admin user directory backed by sys_user and wallet tables. */
@Service
public class UserService {
  private final JdbcTemplate jdbc;
  private final PasswordEncoder passwordEncoder;

  public UserService(JdbcTemplate jdbc, PasswordEncoder passwordEncoder) {
    this.jdbc = jdbc;
    this.passwordEncoder = passwordEncoder;
  }

  /** Verifies a real account instead of granting a role based on its name. */
  public Map<String, Object> authenticate(String username, String password) {
    List<Map<String, Object>> rows = jdbc.queryForList("select id,username,password_hash,role,nickname,status,deleted from sys_user where username=?", username);
    if (rows.isEmpty()) throw new IllegalArgumentException("账号或密码错误");
    Map<String, Object> user = rows.get(0);
    if (((Number) user.get("status")).intValue() != 1 || ((Number) user.get("deleted")).intValue() != 0 || !passwordEncoder.matches(password, String.valueOf(user.get("password_hash")))) {
      throw new IllegalArgumentException("账号或密码错误");
    }
    Map<String, Object> result = new LinkedHashMap<>();
    result.put("id", user.get("id")); result.put("username", user.get("username")); result.put("role", user.get("role")); result.put("nickname", user.get("nickname"));
    return result;
  }

  public List<Map<String, Object>> list(String keyword, String role) {
    StringBuilder sql = new StringBuilder("select u.id,u.username,u.nickname,u.role,u.phone,u.email,u.avatar_url,u.status,u.created_at,coalesce(w.balance,0) balance from sys_user u left join wallet w on w.user_id=u.id where u.deleted=0");
    List<Object> args = new ArrayList<>();
    if (keyword != null && !keyword.isBlank()) {
      sql.append(" and (u.username like ? or coalesce(u.nickname,'') like ? or coalesce(u.phone,'') like ? or coalesce(u.email,'') like ?)");
      String value = "%" + keyword.trim() + "%";
      args.add(value); args.add(value); args.add(value); args.add(value);
    }
    if (role != null && !role.isBlank()) { sql.append(" and u.role=?"); args.add(role.toUpperCase(Locale.ROOT)); }
    sql.append(" order by u.id desc");
    try {
      return jdbc.queryForList(sql.toString(), args.toArray()).stream().map(this::publicView).toList();
    } catch (BadSqlGrammarException missingLegacyColumns) {
      // Allows an existing pre-email/pre-deleted demo database to keep working until migration.sql is applied.
      StringBuilder fallback = new StringBuilder("select u.id,u.username,u.nickname,u.role,u.phone,u.avatar_url,u.status,u.created_at,coalesce(w.balance,0) balance from sys_user u left join wallet w on w.user_id=u.id where u.status=1");
      List<Object> fallbackArgs = new ArrayList<>();
      if (keyword != null && !keyword.isBlank()) {
        fallback.append(" and (u.username like ? or coalesce(u.nickname,'') like ? or coalesce(u.phone,'') like ?)");
        String value = "%" + keyword.trim() + "%";
        fallbackArgs.add(value); fallbackArgs.add(value); fallbackArgs.add(value);
      }
      if (role != null && !role.isBlank()) { fallback.append(" and u.role=?"); fallbackArgs.add(role.toUpperCase(Locale.ROOT)); }
      fallback.append(" order by u.id desc");
      return jdbc.queryForList(fallback.toString(), fallbackArgs.toArray()).stream().map(row -> { row.put("email", ""); return publicView(row); }).toList();
    }
  }

  @Transactional
  public Map<String, Object> create(Map<String, Object> request) {
    String username = required(request, "username");
    String password = required(request, "password");
    String nickname = value(request, "nickname", username);
    String role = normalizedRole(request.get("role"));
    String phone = value(request, "phone", "");
    String email = value(request, "email", "");
    String avatar = value(request, "avatarUrl", "");
    BigDecimal balance = decimal(request.get("balance"));
    if (balance.compareTo(BigDecimal.ZERO) < 0) throw new IllegalArgumentException("初始余额不能小于 0");
    if (password.length() < 6) throw new IllegalArgumentException("密码至少需要 6 位");
    try {
      long id;
      try {
        jdbc.update("insert into sys_user(username,password_hash,role,nickname,phone,email,avatar_url,status,deleted) values(?,?,?,?,?,?,?,1,0)", username, passwordEncoder.encode(password), role, nickname, phone, email, avatar);
      } catch (BadSqlGrammarException legacySchema) {
        jdbc.update("insert into sys_user(username,password_hash,role,nickname,phone,avatar_url,status) values(?,?,?,?,?,?,1)", username, passwordEncoder.encode(password), role, nickname, phone, avatar);
      }
      id = Objects.requireNonNull(jdbc.queryForObject("select id from sys_user where username=?", Long.class, username));
      jdbc.update("insert into wallet(user_id,balance) values(?,?) on duplicate key update balance=values(balance)", id, balance);
      return get(id);
    } catch (DuplicateKeyException duplicate) {
      throw new IllegalArgumentException("账号已存在，请更换账号");
    }
  }

  @Transactional
  public Map<String, Object> update(long id, Map<String, Object> request) {
    String nickname = value(request, "nickname", "");
    String role = normalizedRole(request.get("role"));
    String phone = value(request, "phone", "");
    String email = value(request, "email", "");
    String avatar = value(request, "avatarUrl", "");
    String password = value(request, "password", "");
    try {
      if (password.isBlank()) {
        jdbc.update("update sys_user set nickname=?,role=?,phone=?,email=?,avatar_url=? where id=?", nickname, role, phone, email, avatar, id);
      } else {
        jdbc.update("update sys_user set nickname=?,role=?,phone=?,email=?,avatar_url=?,password_hash=? where id=?", nickname, role, phone, email, avatar, passwordEncoder.encode(password), id);
      }
    } catch (BadSqlGrammarException legacySchema) {
      if (password.isBlank()) jdbc.update("update sys_user set nickname=?,role=?,phone=?,avatar_url=? where id=?", nickname, role, phone, avatar, id);
      else jdbc.update("update sys_user set nickname=?,role=?,phone=?,avatar_url=?,password_hash=? where id=?", nickname, role, phone, avatar, passwordEncoder.encode(password), id);
    }
    if (request.containsKey("balance")) {
      BigDecimal balance = decimal(request.get("balance"));
      if (balance.compareTo(BigDecimal.ZERO) < 0) throw new IllegalArgumentException("余额不能小于 0");
      jdbc.update("insert into wallet(user_id,balance) values(?,?) on duplicate key update balance=values(balance)", id, balance);
    }
    return get(id);
  }

  @Transactional
  public void disable(long id) {
    int updated;
    try {
      updated = jdbc.update("update sys_user set status=0,deleted=1 where id=?", id);
    } catch (BadSqlGrammarException legacySchema) {
      // Older demo databases may not have the soft-delete column yet.
      updated = jdbc.update("update sys_user set status=0 where id=?", id);
    }
    if (updated == 0) throw new IllegalArgumentException("用户不存在");
  }

  public Map<String, Object> get(long id) {
    List<Map<String, Object>> rows = listById(id);
    if (rows.isEmpty()) throw new IllegalArgumentException("用户不存在");
    return publicView(rows.get(0));
  }

  private List<Map<String, Object>> listById(long id) {
    try {
      return jdbc.queryForList("select u.id,u.username,u.nickname,u.role,u.phone,u.email,u.avatar_url,u.status,u.created_at,coalesce(w.balance,0) balance from sys_user u left join wallet w on w.user_id=u.id where u.id=?", id);
    } catch (BadSqlGrammarException missingLegacyColumns) {
      return jdbc.queryForList("select u.id,u.username,u.nickname,u.role,u.phone,u.avatar_url,u.status,u.created_at,coalesce(w.balance,0) balance from sys_user u left join wallet w on w.user_id=u.id where u.id=?", id).stream().peek(row -> row.put("email", "")).toList();
    }
  }

  private Map<String, Object> publicView(Map<String, Object> row) {
    Map<String, Object> view = new LinkedHashMap<>();
    view.put("id", row.get("id")); view.put("username", row.get("username")); view.put("nickname", row.get("nickname"));
    view.put("role", row.get("role")); view.put("phone", row.get("phone")); view.put("email", row.getOrDefault("email", ""));
    view.put("avatarUrl", row.getOrDefault("avatar_url", "")); view.put("status", ((Number) row.getOrDefault("status", 1)).intValue() == 1);
    view.put("balance", row.getOrDefault("balance", BigDecimal.ZERO)); view.put("createdAt", String.valueOf(row.getOrDefault("created_at", "")));
    return view;
  }

  private String required(Map<String, Object> request, String key) { String value = value(request, key, ""); if (value.isBlank()) throw new IllegalArgumentException(key + " 不能为空"); return value; }
  private String value(Map<String, Object> request, String key, String fallback) { String value = Objects.toString(request.get(key), fallback); return value == null ? fallback : value.trim(); }
  private String normalizedRole(Object raw) { String role = Objects.toString(raw, "USER").trim().toUpperCase(Locale.ROOT); if (!List.of("USER", "ADMIN").contains(role)) throw new IllegalArgumentException("角色只能是 USER 或 ADMIN"); return role; }
  private BigDecimal decimal(Object raw) { if (raw == null || String.valueOf(raw).isBlank()) return BigDecimal.ZERO; try { return new BigDecimal(String.valueOf(raw)); } catch (NumberFormatException e) { throw new IllegalArgumentException("余额格式不正确"); } }
}
