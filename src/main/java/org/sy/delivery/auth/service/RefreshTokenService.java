package org.sy.delivery.auth.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.sy.delivery.auth.jwt.JwtProperties;
import org.sy.delivery.auth.jwt.JwtProvider;
import org.sy.delivery.common.BusinessException;
import org.sy.delivery.common.ErrorCode;
import org.sy.delivery.user.domain.UserRole;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;

@Service
@RequiredArgsConstructor
public class RefreshTokenService {

    private static final String KEY_PREFIX = "refresh:";
    private static final int TOKEN_BYTES = 32;

    private final StringRedisTemplate redisTemplate;
    private final JwtProperties jwtProperties;
    private final SecureRandom secureRandom = new SecureRandom();

    // 새 토큰을 만들어 Redis에 저장하고, 원문을 반환한다
    public String issue(Long userId) {
        String refreshToken = generateToken();
        redisTemplate.opsForValue().set(key(refreshToken), userId.toString(), jwtProperties.refreshTokenValidity());
        return refreshToken;
    }

    // 토큰을 꺼내면서 동시에 삭제하고, 주인 userId를 반환한다 (rotation 용)
    public Long consume(String refreshToken) {
        String userId = redisTemplate.opsForValue().getAndDelete(key(refreshToken));
        if (userId == null) {
            throw new BusinessException(ErrorCode.INVALID_REFRESH_TOKEN);
        }
        return Long.valueOf(userId);
    }

    // 토큰을 삭제한다 (로그아웃용)
    public void revoke(String refreshToken) {
        redisTemplate.delete(key(refreshToken));
    }

    // 32바이트 랜덤 > URL에 안전한 문자열
    private String generateToken() {
        byte[] bytes = new byte[TOKEN_BYTES];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    // "refresh:" + SHA-256(토큰)을 16진수로
    private String key(String refreshToken) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(refreshToken.getBytes(StandardCharsets.UTF_8));
            return KEY_PREFIX + HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256을 지원하지 않는 JVM입니다.", e);
        }
    }

}
