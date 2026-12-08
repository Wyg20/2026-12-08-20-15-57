package com.hsbc.demo.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** JwtTokenProvider 单元测试：签发/解析往返、签名校验、过期与非法输入。 */
class JwtTokenProviderTest {

    private static final String SECRET = "hsbc-demo-secret-key-must-be-at-least-32-bytes-long-2026";
    private static final long EXPIRATION = 7_200_000L;

    private JwtTokenProvider provider;

    @BeforeEach
    void setUp() {
        provider = new JwtTokenProvider(SECRET, EXPIRATION);
    }

    private UserPrincipal principal() {
        UserPrincipal principal = new UserPrincipal();
        principal.setUserId(1001L);
        principal.setUsername("demo_customer");
        principal.setRoleCode("CUSTOMER");
        principal.setPasswordHash("irrelevant");
        return principal;
    }

    @Test
    @DisplayName("签发后解析：三段式 JWT 与 Claims 完整往返")
    void createAndParseRoundTrip() {
        // Arrange
        UserPrincipal original = principal();

        // Act
        String token = provider.createToken(original);

        // Assert
        assertNotNull(token);
        assertEquals(3, token.split("\\.").length, "JWT 应为 header.payload.signature 三段式");
        Claims claims = provider.parseClaims(token);
        assertEquals("demo_customer", claims.getSubject());
        assertEquals(1001L, ((Number) claims.get("userId")).longValue());
        assertEquals("CUSTOMER", claims.get("role", String.class));
        assertNotNull(claims.getIssuedAt());
        assertNotNull(claims.getExpiration());

        UserPrincipal parsed = provider.parse(token);
        assertEquals("demo_customer", parsed.getUsername());
        assertEquals(1001L, parsed.getUserId());
        assertEquals("CUSTOMER", parsed.getRoleCode());
        assertEquals("ROLE_CUSTOMER", parsed.getAuthorities().iterator().next().getAuthority(),
                "角色应自动拼接 ROLE_ 前缀，与 hasRole 注解一致");
    }

    @Test
    @DisplayName("有效 Token 校验通过，剩余有效时间落在合理区间")
    void validateValidToken() {
        String token = provider.createToken(principal());

        assertTrue(provider.validate(token));
        long remaining = provider.remainingMillis(token);
        assertTrue(remaining > 0 && remaining <= EXPIRATION,
                "剩余毫秒应在 (0, expiration] 区间，实际=" + remaining);
        assertEquals("demo_customer", provider.getUsername(token));
    }

    @Test
    @DisplayName("签名被篡改的 Token 必须被拒绝")
    void tamperedTokenRejected() {
        String token = provider.createToken(principal());
        String[] parts = token.split("\\.");
        char first = parts[2].charAt(0);
        char replacement = first == 'A' ? 'B' : 'A';
        String tampered = parts[0] + "." + parts[1] + "." + replacement + parts[2].substring(1);

        assertFalse(provider.validate(tampered), "签名被篡改应校验失败");
        assertNull(provider.getUsername(tampered));
        assertThrows(Exception.class, () -> provider.parseClaims(tampered));
    }

    @Test
    @DisplayName("过期 Token 校验失败且剩余毫秒为 0")
    void expiredTokenRejected() throws InterruptedException {
        JwtTokenProvider shortLived = new JwtTokenProvider(SECRET, 5L);
        String token = shortLived.createToken(principal());
        Thread.sleep(50L);

        assertFalse(shortLived.validate(token), "过期 Token 应校验失败");
        assertEquals(0L, shortLived.remainingMillis(token));
    }

    @Test
    @DisplayName("非法格式 Token 安全降级，不抛异常")
    void malformedTokenSafe() {
        assertFalse(provider.validate("not-a-jwt"));
        assertFalse(provider.validate(""));
        assertNull(provider.getUsername("not-a-jwt"));
        assertEquals(0L, provider.remainingMillis("not-a-jwt"));
    }
}
