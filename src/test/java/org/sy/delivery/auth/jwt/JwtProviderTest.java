package org.sy.delivery.auth.jwt;

import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.sy.delivery.user.domain.UserRole;

import java.time.Duration;
import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * JwtProvider 단위 테스트. Spring 없이 객체를 직접 만들어서 빠르게 검증한다.
 */
class JwtProviderTest {

    // 테스트 전용 비밀 키 (32바이트). 실제 키는 .env에만 둔다.
    private static final String SECRET = Base64.getEncoder()
            .encodeToString("test-secret-key-must-be-32-bytes".getBytes());
    private static final String OTHER_SECRET = Base64.getEncoder()
            .encodeToString("other-secret-key-also-32-bytes!!".getBytes());

    private JwtProvider provider(String secret, Duration validity) {
        return new JwtProvider(new JwtProperties(secret, validity, Duration.ofDays(14)));
    }

    @Test
    @DisplayName("발급한 토큰을 검증하면 회원 ID와 역할을 그대로 꺼낼 수 있다")
    void createAndParse() {
        JwtProvider provider = provider(SECRET, Duration.ofMinutes(30));

        String token = provider.createAccessToken(1234567890123456789L, UserRole.OWNER);
        AuthUser authUser = provider.parse(token);

        assertThat(authUser.userId()).isEqualTo(1234567890123456789L);
        assertThat(authUser.role()).isEqualTo(UserRole.OWNER);
    }

    @Test
    @DisplayName("토큰 내용을 조작하면 서명이 맞지 않아 검증에 실패한다")
    void tamperedToken() {
        JwtProvider provider = provider(SECRET, Duration.ofMinutes(30));
        String token = provider.createAccessToken(1L, UserRole.CUSTOMER);

        // 토큰은 "헤더.내용.서명" 구조. 내용 부분을 다른 회원의 것으로 바꿔치기한다.
        String[] parts = token.split("\\.");
        String otherPayload = provider.createAccessToken(2L, UserRole.OWNER).split("\\.")[1];
        String tampered = parts[0] + "." + otherPayload + "." + parts[2];

        assertThatThrownBy(() -> provider.parse(tampered))
                .isInstanceOf(JwtException.class);
    }

    @Test
    @DisplayName("다른 비밀 키로 서명한 토큰은 검증에 실패한다")
    void tokenSignedWithOtherKey() {
        String token = provider(OTHER_SECRET, Duration.ofMinutes(30)).createAccessToken(1L, UserRole.CUSTOMER);

        assertThatThrownBy(() -> provider(SECRET, Duration.ofMinutes(30)).parse(token))
                .isInstanceOf(JwtException.class);
    }

    @Test
    @DisplayName("만료된 토큰은 검증에 실패한다")
    void expiredToken() {
        // 유효 시간을 음수로 주면 발급 즉시 만료된 토큰이 만들어진다
        JwtProvider provider = provider(SECRET, Duration.ofSeconds(-1));
        String token = provider.createAccessToken(1L, UserRole.CUSTOMER);

        assertThatThrownBy(() -> provider.parse(token))
                .isInstanceOf(ExpiredJwtException.class);
    }

    @Test
    @DisplayName("토큰에는 비밀번호나 이메일이 들어 있지 않다")
    void tokenDoesNotContainSensitiveData() {
        String token = provider(SECRET, Duration.ofMinutes(30)).createAccessToken(1L, UserRole.CUSTOMER);

        // 내용 부분은 암호화가 아니라 Base64 인코딩이라 누구나 읽을 수 있다
        String payload = new String(Base64.getUrlDecoder().decode(token.split("\\.")[1]));

        assertThat(payload).contains("\"sub\":\"1\"", "\"role\":\"CUSTOMER\"");
        assertThat(payload).doesNotContain("password", "email");
    }
}
