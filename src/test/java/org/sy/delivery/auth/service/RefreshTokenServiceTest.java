package org.sy.delivery.auth.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.sy.delivery.support.IntegrationTestSupport;
import org.sy.delivery.common.BusinessException;
import org.sy.delivery.common.ErrorCode;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
class RefreshTokenServiceTest extends IntegrationTestSupport {

    @Autowired
    RefreshTokenService refreshTokenService;

    @Autowired
    StringRedisTemplate redisTemplate;

    @Test
    @DisplayName("발급한 토큰을 consume하면 주인 userId를 돌려준다")
    void issueAndConsume() {
        String token = refreshTokenService.issue(1L);

        assertThat(refreshTokenService.consume(token)).isEqualTo(1L);
    }

    @Test
    @DisplayName("발급할 때마다 서로 다른 토큰이 나온다")
    void issueUniqueTokens() {
        String first = refreshTokenService.issue(1L);
        String second = refreshTokenService.issue(1L);

        assertThat(first).isNotEqualTo(second);
    }

    @Test
    @DisplayName("한 번 consume한 토큰은 다시 쓸 수 없다 (rotation)")
    void consumeTwiceFails() {
        String token = refreshTokenService.issue(1L);
        refreshTokenService.consume(token);

        assertThatThrownBy(() -> refreshTokenService.consume(token))
                .isInstanceOf(BusinessException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.INVALID_REFRESH_TOKEN);
    }

    @Test
    @DisplayName("revoke한 토큰은 consume할 수 없다 (로그아웃)")
    void revokedTokenFails() {
        String token = refreshTokenService.issue(1L);
        refreshTokenService.revoke(token);

        assertThatThrownBy(() -> refreshTokenService.consume(token))
                .isInstanceOf(BusinessException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.INVALID_REFRESH_TOKEN);
    }

    @Test
    @DisplayName("발급한 적 없는 토큰은 consume할 수 없다")
    void unknownTokenFails() {
        assertThatThrownBy(() -> refreshTokenService.consume("not-issued-token"))
                .isInstanceOf(BusinessException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.INVALID_REFRESH_TOKEN);
    }

    @Test
    @DisplayName("Redis에는 원문이 아닌 해시 키로, 14일 TTL과 함께 저장된다")
    void storedAsHashWithTtl() throws Exception {
        String token = refreshTokenService.issue(1L);

        assertThat(redisTemplate.hasKey(token)).isFalse();
        assertThat(redisTemplate.hasKey("refresh:" + token)).isFalse();

        String hashedKey = "refresh:" + sha256Hex(token);
        assertThat(redisTemplate.opsForValue().get(hashedKey)).isEqualTo("1");

        Long ttlSeconds = redisTemplate.getExpire(hashedKey, TimeUnit.SECONDS);
        assertThat(ttlSeconds).isBetween(TimeUnit.DAYS.toSeconds(14) - 60, TimeUnit.DAYS.toSeconds(14));
    }

    @Test
    @DisplayName("같은 토큰으로 동시에 consume해도 하나만 성공한다")
    void concurrentConsumeOnlyOneSucceeds() throws Exception {
        String token = refreshTokenService.issue(1L);
        int threads = 10;
        Callable<Boolean> task = () -> {
            try {
                refreshTokenService.consume(token);
                return true;
            } catch (BusinessException e) {
                return false;
            }
        };

        List<Future<Boolean>> results;
        try (ExecutorService executor = Executors.newFixedThreadPool(threads)) {
            results = executor.invokeAll(java.util.Collections.nCopies(threads, task));
        }

        long successCount = 0;
        for (Future<Boolean> result : results) {
            if (result.get()) {
                successCount++;
            }
        }
        assertThat(successCount).isEqualTo(1);
    }

    private String sha256Hex(String value) throws Exception {
        byte[] hash = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
        return HexFormat.of().formatHex(hash);
    }
}