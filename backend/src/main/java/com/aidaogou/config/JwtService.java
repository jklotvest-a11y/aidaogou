package com.aidaogou.config;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class JwtService {
  private final SecretKey key;

  public JwtService(@Value("${aidaogou.jwt-secret}") String secret) {
    try { key = Keys.hmacShaKeyFor(MessageDigest.getInstance("SHA-256").digest(secret.getBytes(StandardCharsets.UTF_8))); }
    catch (Exception e) { throw new IllegalStateException("无法初始化 JWT 签名密钥", e); }
  }

  public String issue(String username, String role) {
    Instant now = Instant.now();
    return Jwts.builder().subject(username).claim("role", role).issuedAt(Date.from(now)).expiration(Date.from(now.plus(2, ChronoUnit.HOURS))).signWith(key).compact();
  }

  public String issue(String username, String role, long userId) {
    Instant now = Instant.now();
    return Jwts.builder().subject(username).claim("role", role).claim("userId", userId).issuedAt(Date.from(now)).expiration(Date.from(now.plus(2, ChronoUnit.HOURS))).signWith(key).compact();
  }

  public Claims parse(String token) { return Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload(); }
}
