package com.aidaogou.service;

import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.*;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.BadSqlGrammarException;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Stores administrator-managed provider credentials without ever returning the raw secret to a browser. */
@Service
public class ModelConfigService {
  private final JdbcTemplate jdbc;
  private final byte[] encryptionKey;
  private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).build();

  public ModelConfigService(JdbcTemplate jdbc,
      @Value("${aidaogou.model-config-encryption-key:${aidaogou.jwt-secret}}") String secret) {
    this.jdbc = jdbc;
    try {
      this.encryptionKey = MessageDigest.getInstance("SHA-256").digest(secret.getBytes(StandardCharsets.UTF_8));
    } catch (Exception e) {
      throw new IllegalStateException("无法初始化模型配置加密器", e);
    }
  }

  public List<Map<String, Object>> list() {
    try {
      return jdbc.queryForList(modernSelect()).stream().map(this::publicView).toList();
    } catch (BadSqlGrammarException legacySchema) {
      return jdbc.queryForList(legacySelect()).stream().map(this::publicView).toList();
    }
  }

  @Transactional
  public Map<String, Object> save(Map<String, Object> request) {
    String name = required(request, "name");
    String provider = required(request, "provider").toUpperCase(Locale.ROOT);
    String model = required(request, "modelName");
    String endpoint = required(request, "endpoint");
    String type = required(request, "modelType").toUpperCase(Locale.ROOT);
    boolean supportedPair = ("MINIMAX".equals(provider) && "CHAT".equals(type))
        || ("DEEPSEEK".equals(provider) && "CHAT".equals(type))
        || ("BAILIAN".equals(provider) && "EMBEDDING".equals(type));
    if (!supportedPair || !endpoint.startsWith("https://")) {
      throw new IllegalArgumentException("模型配置不合法：对话模型支持 MiniMax/DeepSeek，向量模型支持阿里云百炼，且 Endpoint 必须使用 HTTPS");
    }

    boolean enabled = booleanValue(request.getOrDefault("enabled", true));
    Long id = request.get("id") == null ? null : Long.valueOf(String.valueOf(request.get("id")));
    String apiKey = String.valueOf(request.getOrDefault("apiKey", "")).trim();
    BigDecimal temperature = decimalOrNull(request.get("temperature"));
    Integer maxOutputTokens = integerOrNull(request.get("maxOutputTokens"));
    if (temperature != null && (temperature.compareTo(BigDecimal.ZERO) < 0 || temperature.compareTo(new BigDecimal("2")) > 0)) {
      throw new IllegalArgumentException("温度必须在 0 到 2 之间");
    }
    if (maxOutputTokens != null && (maxOutputTokens < 1 || maxOutputTokens > 128000)) {
      throw new IllegalArgumentException("最大输出必须在 1 到 128000 之间");
    }
    String usageDescription = Objects.toString(request.getOrDefault("usageDescription", ""), "").trim();

    try {
      if (id == null) {
        jdbc.update("insert into ai_model_config(name,provider,model_name,endpoint,api_key_encrypted,model_type,temperature,max_output_tokens,usage_description,enabled) values(?,?,?,?,?,?,?,?,?,?)",
            name, provider, model, endpoint, apiKey.isBlank() ? "" : encrypt(apiKey), type, temperature, maxOutputTokens, usageDescription, enabled);
        id = jdbc.queryForObject("select last_insert_id()", Long.class);
      } else {
        if (apiKey.isBlank()) {
          jdbc.update("update ai_model_config set name=?,provider=?,model_name=?,endpoint=?,model_type=?,temperature=?,max_output_tokens=?,usage_description=?,enabled=? where id=?",
              name, provider, model, endpoint, type, temperature, maxOutputTokens, usageDescription, enabled, id);
        } else {
          jdbc.update("update ai_model_config set name=?,provider=?,model_name=?,endpoint=?,api_key_encrypted=?,model_type=?,temperature=?,max_output_tokens=?,usage_description=?,enabled=? where id=?",
              name, provider, model, endpoint, encrypt(apiKey), type, temperature, maxOutputTokens, usageDescription, enabled, id);
        }
      }
    } catch (BadSqlGrammarException legacySchema) {
      if (id == null) {
        jdbc.update("insert into ai_model_config(name,provider,model_name,endpoint,api_key_encrypted,model_type,enabled) values(?,?,?,?,?,?,?)",
            name, provider, model, endpoint, apiKey.isBlank() ? "" : encrypt(apiKey), type, enabled);
        id = jdbc.queryForObject("select last_insert_id()", Long.class);
      } else if (apiKey.isBlank()) {
        jdbc.update("update ai_model_config set name=?,provider=?,model_name=?,endpoint=?,model_type=?,enabled=? where id=?",
            name, provider, model, endpoint, type, enabled, id);
      } else {
        jdbc.update("update ai_model_config set name=?,provider=?,model_name=?,endpoint=?,api_key_encrypted=?,model_type=?,enabled=? where id=?",
            name, provider, model, endpoint, encrypt(apiKey), type, enabled, id);
      }
    }
    if (enabled) jdbc.update("update ai_model_config set enabled=0 where model_type=? and id<>?", type, id);
    return find(id);
  }

  private Map<String, Object> find(long id) {
    try {
      return jdbc.queryForList(modernSelect() + " where id=?", id).stream().findFirst()
          .map(this::publicView).orElseThrow(() -> new IllegalArgumentException("模型配置不存在"));
    } catch (BadSqlGrammarException legacySchema) {
      return jdbc.queryForList(legacySelect() + " where id=?", id).stream().findFirst()
          .map(this::publicView).orElseThrow(() -> new IllegalArgumentException("模型配置不存在"));
    }
  }

  @Transactional
  public void remove(long id) {
    int updated = jdbc.update("delete from ai_model_config where id=?", id);
    if (updated == 0) throw new IllegalArgumentException("模型配置不存在");
  }

  public Map<String, Object> test(long id) {
    Map<String, Object> row = jdbc.queryForMap("select * from ai_model_config where id=?", id);
    String encrypted = Objects.toString(row.get("api_key_encrypted"), "");
    if (encrypted.isBlank()) return Map.of("ok", false, "status", "NOT_CONFIGURED", "message", "请先填写 API Key 后再测试");
    String endpoint = Objects.toString(row.get("endpoint"), "").replaceAll("/+$", "");
    String provider = Objects.toString(row.get("provider"), "");
    String model = Objects.toString(row.get("model_name"), "");
    boolean embedding = "BAILIAN".equals(provider);
    String path = embedding ? "/embeddings" : "/chat/completions";
    String payload = embedding
        ? "{\"model\":\"" + json(model) + "\",\"input\":\"连通性测试\"}"
        : "{\"model\":\"" + json(model) + "\",\"messages\":[{\"role\":\"user\",\"content\":\"ping\"}],\"max_tokens\":1}";
    try {
      HttpRequest request = HttpRequest.newBuilder(URI.create(endpoint + path)).timeout(Duration.ofSeconds(15))
          .header("Authorization", "Bearer " + decrypt(encrypted))
          .header("Content-Type", MediaType.APPLICATION_JSON_VALUE)
          .POST(HttpRequest.BodyPublishers.ofString(payload)).build();
      HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
      boolean ok = response.statusCode() >= 200 && response.statusCode() < 300;
      return Map.of("ok", ok, "status", ok ? "CONNECTED" : "FAILED", "httpStatus", response.statusCode(),
          "message", ok ? "连通性测试成功" : "服务返回异常，请检查模型、Key 与 Endpoint");
    } catch (Exception e) {
      return Map.of("ok", false, "status", "FAILED", "message", "无法连接模型服务：" + e.getClass().getSimpleName());
    }
  }

  /**
   * Returns the one enabled chat configuration for server-side use only. The API key
   * is decrypted inside the backend and is never included in a controller response.
   */
  public Optional<ActiveChatConfig> activeChatConfig() {
    List<Map<String, Object>> rows = jdbc.queryForList(
        "select provider,model_name,endpoint,api_key_encrypted,temperature,max_output_tokens "
            + "from ai_model_config where model_type='CHAT' and enabled=1 order by updated_at desc, id desc limit 1");
    if (rows.isEmpty()) return Optional.empty();
    Map<String, Object> row = rows.getFirst();
    String encrypted = Objects.toString(row.get("api_key_encrypted"), "");
    if (encrypted.isBlank()) return Optional.empty();
    return Optional.of(new ActiveChatConfig(
        Objects.toString(row.get("provider"), ""),
        Objects.toString(row.get("model_name"), ""),
        Objects.toString(row.get("endpoint"), ""),
        decrypt(encrypted),
        decimalOrNull(row.get("temperature")),
        integerOrNull(row.get("max_output_tokens"))));
  }

  public record ActiveChatConfig(String provider, String modelName, String endpoint,
      String apiKey, BigDecimal temperature, Integer maxOutputTokens) { }

  /**
   * Returns the enabled embedding configuration for server-side RAG work.
   * The decrypted key remains in the backend and is never exposed through an API response.
   */
  public Optional<ActiveEmbeddingConfig> activeEmbeddingConfig() {
    List<Map<String, Object>> rows = jdbc.queryForList(
        "select provider,model_name,endpoint,api_key_encrypted from ai_model_config "
            + "where model_type='EMBEDDING' and enabled=1 order by updated_at desc, id desc limit 1");
    if (rows.isEmpty()) return Optional.empty();
    Map<String, Object> row = rows.getFirst();
    String encrypted = Objects.toString(row.get("api_key_encrypted"), "");
    if (encrypted.isBlank()) return Optional.empty();
    return Optional.of(new ActiveEmbeddingConfig(
        Objects.toString(row.get("provider"), ""),
        Objects.toString(row.get("model_name"), ""),
        Objects.toString(row.get("endpoint"), ""),
        decrypt(encrypted)));
  }

  public record ActiveEmbeddingConfig(String provider, String modelName, String endpoint,
      String apiKey) { }

  private String modernSelect() {
    return "select id,name,provider,model_name,endpoint,model_type,temperature,max_output_tokens,usage_description,enabled,created_at,updated_at,api_key_encrypted from ai_model_config";
  }

  private String legacySelect() {
    return "select id,name,provider,model_name,endpoint,model_type,enabled,created_at,created_at as updated_at,api_key_encrypted from ai_model_config";
  }

  private Map<String, Object> publicView(Map<String, Object> row) {
    Map<String, Object> view = new LinkedHashMap<>();
    view.put("id", row.get("id"));
    view.put("name", row.get("name"));
    view.put("provider", row.get("provider"));
    view.put("modelName", row.get("model_name"));
    view.put("endpoint", row.get("endpoint"));
    view.put("modelType", row.get("model_type"));
    view.put("temperature", row.get("temperature"));
    view.put("maxOutputTokens", row.get("max_output_tokens"));
    view.put("usageDescription", Objects.toString(row.get("usage_description"), ""));
    view.put("enabled", booleanValue(row.get("enabled")));
    view.put("createdAt", String.valueOf(row.getOrDefault("created_at", "")));
    view.put("updatedAt", String.valueOf(row.getOrDefault("updated_at", row.getOrDefault("created_at", ""))));
    String key = Objects.toString(row.get("api_key_encrypted"), "");
    view.put("apiKeyConfigured", !key.isBlank());
    view.put("apiKeyMasked", key.isBlank() ? "未配置" : "••••••••" + Math.abs(key.hashCode() % 10000));
    return view;
  }

  private String required(Map<String, Object> request, String key) {
    String value = Objects.toString(request.get(key), "").trim();
    if (value.isBlank()) throw new IllegalArgumentException(key + " 不能为空");
    return value;
  }

  private BigDecimal decimalOrNull(Object raw) {
    if (raw == null || String.valueOf(raw).isBlank()) return null;
    try {
      return new BigDecimal(String.valueOf(raw)).setScale(2, java.math.RoundingMode.HALF_UP);
    } catch (NumberFormatException e) {
      throw new IllegalArgumentException("温度格式不正确");
    }
  }

  private Integer integerOrNull(Object raw) {
    if (raw == null || String.valueOf(raw).isBlank()) return null;
    try {
      return Integer.valueOf(String.valueOf(raw));
    } catch (NumberFormatException e) {
      throw new IllegalArgumentException("最大输出必须是整数");
    }
  }

  private boolean booleanValue(Object raw) {
    if (raw instanceof Boolean value) return value;
    if (raw instanceof Number value) return value.intValue() == 1;
    String value = Objects.toString(raw, "false");
    return "1".equals(value) || "true".equalsIgnoreCase(value) || "yes".equalsIgnoreCase(value);
  }

  private String json(String value) {
    return value.replace("\\", "\\\\").replace("\"", "\\\"");
  }

  private String encrypt(String plain) {
    try {
      byte[] iv = new byte[12];
      new SecureRandom().nextBytes(iv);
      Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
      cipher.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(encryptionKey, "AES"), new GCMParameterSpec(128, iv));
      byte[] body = cipher.doFinal(plain.getBytes(StandardCharsets.UTF_8));
      byte[] output = new byte[iv.length + body.length];
      System.arraycopy(iv, 0, output, 0, iv.length);
      System.arraycopy(body, 0, output, iv.length, body.length);
      return Base64.getEncoder().encodeToString(output);
    } catch (Exception e) {
      throw new IllegalStateException("API Key 加密失败", e);
    }
  }

  private String decrypt(String value) {
    try {
      byte[] input = Base64.getDecoder().decode(value);
      byte[] iv = Arrays.copyOfRange(input, 0, 12);
      byte[] body = Arrays.copyOfRange(input, 12, input.length);
      Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
      cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(encryptionKey, "AES"), new GCMParameterSpec(128, iv));
      return new String(cipher.doFinal(body), StandardCharsets.UTF_8);
    } catch (Exception e) {
      throw new IllegalStateException("API Key 解密失败，请检查加密密钥是否变更", e);
    }
  }
}
