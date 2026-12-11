package org.sy.delivery.auth.jwt;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Component;
import org.sy.delivery.user.domain.UserRole;

import javax.crypto.SecretKey;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;

@Component
public class JwtProvider {

    private static final String ROLE_CLAIM = "role";

    private final SecretKey key;
    private final Duration accessTokenValidity;

    public JwtProvider(JwtProperties properties) {
        // Base64 문자열인 비밀 키를 바이트로 풀어서, 서명용 키 객체로 만든다
        this.key = Keys.hmacShaKeyFor(Decoders.BASE64.decode(properties.secret()));
        this.accessTokenValidity = properties.accessTokenValidity();
    }


    public String createAccessToken(Long userId, UserRole role) {
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(userId.toString())
                .claim(ROLE_CLAIM, role.name())
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(accessTokenValidity)))
                .signWith(key)
                .compact();
    }


    public AuthUser parse(String token) {
        // 서명 검증 + 만료 검사를 한 번에. 실패하면 JwtException
        Claims claims = Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload();

        Long userId = Long.valueOf(claims.getSubject());                            // subject를 Long으로
        UserRole role = UserRole.valueOf(claims.get(ROLE_CLAIM, String.class));     // role 클레임을 enum으로
        return new AuthUser(userId, role);
    }

}
