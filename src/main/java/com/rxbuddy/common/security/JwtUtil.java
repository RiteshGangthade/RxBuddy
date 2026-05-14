package com.rxbuddy.common.security;

import com.rxbuddy.common.config.AppProperties;
import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class JwtUtil {

    private final AppProperties appProperties;

    private SecretKey getSigningKey() {
        return Keys.hmacShaKeyFor(appProperties.getJwt().getSecret().getBytes(StandardCharsets.UTF_8));
    }

    public String generateAccessToken(UserPrincipal principal) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("userId", principal.getId());
        claims.put("name", principal.getName());
        claims.put("tenantId", principal.getTenantId());
        claims.put("storeId", principal.getStoreId());
        claims.put("role", principal.getRoleCode());
        claims.put("type", "access");

        return Jwts.builder()
                .claims(claims)
                .subject(principal.getPhone())
                .issuer(appProperties.getJwt().getIssuer())
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + appProperties.getJwt().getExpiration()))
                .signWith(getSigningKey())
                .compact();
    }

    public String generateRefreshToken(UserPrincipal principal) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("userId", principal.getId());
        claims.put("tenantId", principal.getTenantId());
        claims.put("type", "refresh");

        return Jwts.builder()
                .claims(claims)
                .subject(principal.getPhone())
                .issuer(appProperties.getJwt().getIssuer())
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + appProperties.getJwt().getRefreshExpiration()))
                .signWith(getSigningKey())
                .compact();
    }

    public Claims parseToken(String token) {
        return Jwts.parser()
                .verifyWith(getSigningKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public boolean validateToken(String token) {
        try {
            parseToken(token);
            return true;
        } catch (JwtException | IllegalArgumentException ex) {
            log.warn("Invalid JWT token: {}", ex.getMessage());
            return false;
        }
    }

    public String getPhoneFromToken(String token) {
        return parseToken(token).getSubject();
    }

    public Long getTenantIdFromToken(String token) {
        Object tenantId = parseToken(token).get("tenantId");
        return tenantId != null ? ((Number) tenantId).longValue() : null;
    }

    public Long getStoreIdFromToken(String token) {
        Object storeId = parseToken(token).get("storeId");
        return storeId != null ? ((Number) storeId).longValue() : null;
    }

    public String getRoleFromToken(String token) {
        Object role = parseToken(token).get("role");
        return role != null ? role.toString() : null;
    }

    public boolean isAccessToken(String token) {
        return "access".equals(parseToken(token).get("type"));
    }

    public boolean isRefreshToken(String token) {
        return "refresh".equals(parseToken(token).get("type"));
    }
}
