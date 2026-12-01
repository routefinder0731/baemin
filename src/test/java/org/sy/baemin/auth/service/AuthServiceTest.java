package org.sy.baemin.auth.service;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.sy.baemin.auth.dto.LoginRequest;
import org.sy.baemin.auth.dto.TokenResponse;
import org.sy.baemin.auth.dto.SignupRequest;
import org.sy.baemin.auth.jwt.AuthUser;
import org.sy.baemin.auth.jwt.JwtProvider;
import org.sy.baemin.common.BusinessException;
import org.sy.baemin.common.ErrorCode;
import org.sy.baemin.support.IntegrationTestSupport;
import org.sy.baemin.user.domain.UserRepository;
import org.sy.baemin.user.domain.UserRole;
import org.sy.baemin.user.service.UserService;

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
        userService.signup(new SignupRequest("kim@baemin.com", "pass1234!", "김배민", UserRole.CUSTOMER));
    }

    @AfterEach
    void cleanUp() {
        userRepository.deleteAllInBatch();
    }

    @Test
    @DisplayName("이메일과 비밀번호가 맞으면 회원 ID와 역할이 담긴 토큰을 발급한다")
    void loginSuccess() {
        TokenResponse tokenResponse = authService.login(new LoginRequest("kim@baemin.com", "pass1234!"));

        AuthUser authUser = jwtProvider.parse(tokenResponse.accessToken());
        Long savedId = userRepository.findByEmail("kim@baemin.com").orElseThrow().getId();
        assertThat(authUser.userId()).isEqualTo(savedId);
        assertThat(authUser.role()).isEqualTo(UserRole.CUSTOMER);
        assertThat(refreshTokenService.consume(tokenResponse.refreshToken())).isEqualTo(savedId);
    }

    @Test
    @DisplayName("비밀번호가 틀리면 INVALID_CREDENTIALS 예외가 발생한다")
    void wrongPassword() {
        assertThatThrownBy(() -> authService.login(new LoginRequest("kim@baemin.com", "wrong1234!")))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.INVALID_CREDENTIALS);
    }

    @Test
    @DisplayName("가입되지 않은 이메일도 비밀번호 불일치와 같은 INVALID_CREDENTIALS 예외가 발생한다")
    void unknownEmail() {
        assertThatThrownBy(() -> authService.login(new LoginRequest("nobody@baemin.com", "pass1234!")))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.INVALID_CREDENTIALS);
    }
}
