package com.hsbc.demo.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** JWT 签发与解析（JJWT 0.12.6 API）。 */
@Component
public class JwtTokenProvider {

    private final SecretKey secretKey;
    private final long expirationMillis;

    public JwtTokenProvider(@Value("${jwt.secret}") String secret,
                            @Value("${jwt.expiration}") long expirationMillis) {
        this.secretKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.expirationMillis = expirationMillis;
    }

    /** 签发 Token，Claim 含 sub=username、userId(Long)、role、iat、exp。 */
    public String createToken(UserPrincipal principal) {
        long now = System.currentTimeMillis();
        return Jwts.builder()
                .subject(principal.getUsername())
                .claim("userId", principal.getUserId())
                .claim("role", principal.getRoleCode())
                .issuedAt(new Date(now))
                .expiration(new Date(now + expirationMillis))
                .signWith(secretKey)
                .compact();
    }

    /** 解析 Token 的 Claims，签名或格式非法时抛出异常。 */
    public Claims parseClaims(String token) {
        return Jwts.parser()
                .verifyWith(secretKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    /** 解析 Token 为登录主体。 */
    public UserPrincipal parse(String token) {
        Claims claims = parseClaims(token);
        UserPrincipal principal = new UserPrincipal();
        principal.setUsername(claims.getSubject());
        Number userId = claims.get("userId", Number.class);
        principal.setUserId(userId == null ? null : userId.longValue());
        principal.setRoleCode(claims.get("role", String.class));
        return principal;
    }

    /** 校验 Token 是否有效（未过期且签名正确）。 */
    public boolean validate(String token) {
        try {
            Claims claims = parseClaims(token);
            return claims.getExpiration() != null && claims.getExpiration().after(new Date());
        } catch (Exception ex) {
            return false;
        }
    }

    /** 返回 Token 剩余有效毫秒数，已过期或非法时返回 0（用于退出黑名单 TTL）。 */
    public long remainingMillis(String token) {
        try {
            Claims claims = parseClaims(token);
            long remaining = claims.getExpiration().getTime() - System.currentTimeMillis();
            return Math.max(remaining, 0L);
        } catch (Exception ex) {
            return 0L;
        }
    }

    /** 从 Token 中直接读取用户名，失败返回 null。 */
    public String getUsername(String token) {
        try {
            return parseClaims(token).getSubject();
        } catch (Exception ex) {
            return null;
        }
    }
}
