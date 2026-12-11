package org.sy.delivery.auth.service;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.sy.delivery.auth.dto.LoginRequest;
import org.sy.delivery.auth.dto.TokenResponse;
import org.sy.delivery.auth.dto.SignupRequest;
import org.sy.delivery.auth.jwt.AuthUser;
import org.sy.delivery.auth.jwt.JwtProvider;
import org.sy.delivery.common.BusinessException;
import org.sy.delivery.common.ErrorCode;
import org.sy.delivery.support.IntegrationTestSupport;
import org.sy.delivery.user.domain.UserRepository;
import org.sy.delivery.user.domain.UserRole;
import org.sy.delivery.user.service.UserService;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
class AuthServiceTest extends IntegrationTestSupport {

    @Autowired
    RefreshTokenService refreshTokenService;

    @Autowired
    AuthService authService;

    @Autowired
    UserService userService;

    @Autowired
    UserRepository userRepository;

    @Autowired
    JwtProvider jwtProvider;

    @BeforeEach
    void setUp() {
        userService.signup(new SignupRequest("kim@delivery.com", "pass1234!", "김배달", UserRole.CUSTOMER));
    }

    @AfterEach
    void cleanUp() {
        userRepository.deleteAllInBatch();
    }

    @Test
    @DisplayName("이메일과 비밀번호가 맞으면 회원 ID와 역할이 담긴 토큰을 발급한다")
    void loginSuccess() {
        TokenResponse tokenResponse = authService.login(new LoginRequest("kim@delivery.com", "pass1234!"));

        AuthUser authUser = jwtProvider.parse(tokenResponse.accessToken());
        Long savedId = userRepository.findByEmail("kim@delivery.com").orElseThrow().getId();
        assertThat(authUser.userId()).isEqualTo(savedId);
        assertThat(authUser.role()).isEqualTo(UserRole.CUSTOMER);
        assertThat(refreshTokenService.consume(tokenResponse.refreshToken())).isEqualTo(savedId);
    }

    @Test
    @DisplayName("비밀번호가 틀리면 INVALID_CREDENTIALS 예외가 발생한다")
    void wrongPassword() {
        assertThatThrownBy(() -> authService.login(new LoginRequest("kim@delivery.com", "wrong1234!")))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.INVALID_CREDENTIALS);
    }

    @Test
    @DisplayName("가입되지 않은 이메일도 비밀번호 불일치와 같은 INVALID_CREDENTIALS 예외가 발생한다")
    void unknownEmail() {
        assertThatThrownBy(() -> authService.login(new LoginRequest("nobody@delivery.com", "pass1234!")))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.INVALID_CREDENTIALS);
    }
}
