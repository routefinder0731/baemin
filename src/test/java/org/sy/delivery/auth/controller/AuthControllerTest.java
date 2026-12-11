package org.sy.delivery.auth.controller;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.sy.delivery.auth.dto.TokenResponse;
import org.sy.delivery.auth.dto.SignupResponse;
import org.sy.delivery.auth.jwt.JwtProvider;
import org.sy.delivery.auth.service.AuthService;
import org.sy.delivery.common.config.SecurityConfig;
import org.sy.delivery.common.BusinessException;
import org.sy.delivery.common.ErrorCode;
import org.sy.delivery.user.domain.UserRole;
import org.sy.delivery.user.service.UserService;

import static org.hamcrest.Matchers.startsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 컨트롤러만 띄워서 요청·응답 형식과 입력값 검증을 확인한다.
 * 서비스는 가짜(Mock)로 바꿔서, DB 없이 "서비스가 이렇게 답하면 컨트롤러는 이렇게 응답한다"만 본다.
 * 실제 보안 설정(SecurityConfig)을 함께 불러와, /api/v1/auth/** 가 로그인 없이 열려 있는지도 확인한다.
 */
@WebMvcTest(AuthController.class)
@Import(SecurityConfig.class)
class AuthControllerTest {

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    UserService userService;

    @MockitoBean
    AuthService authService;

    @MockitoBean
    JwtProvider jwtProvider;   // SecurityConfig가 필터를 만들 때 필요

    private static final String VALID_BODY = """
            {"email":"kim@delivery.com","password":"pass1234!","name":"김배달","role":"CUSTOMER"}
            """;

    @Test
    @DisplayName("회원가입에 성공하면 201과 회원 정보를 응답한다 (ID는 문자열)")
    void signupSuccess() throws Exception {
        given(userService.signup(any()))
                .willReturn(new SignupResponse("1234567890123456789", "kim@delivery.com", "김배달", UserRole.CUSTOMER));

        mockMvc.perform(post("/api/v1/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value("1234567890123456789"))
                .andExpect(jsonPath("$.email").value("kim@delivery.com"))
                .andExpect(jsonPath("$.password").doesNotExist());   // 비밀번호는 응답에 없어야 함
    }

    @Test
    @DisplayName("이메일 형식이 틀리면 400이고, 서비스는 호출되지 않는다")
    void invalidEmail() throws Exception {
        mockMvc.perform(post("/api/v1/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"not-an-email","password":"pass1234!","name":"김배달","role":"CUSTOMER"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(startsWith("email: ")));

        verify(userService, never()).signup(any());
    }

    @Test
    @DisplayName("비밀번호가 8자 미만이면 400이다")
    void shortPassword() throws Exception {
        mockMvc.perform(post("/api/v1/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"kim@delivery.com","password":"short","name":"김배달","role":"CUSTOMER"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(startsWith("password: ")));
    }

    @Test
    @DisplayName("비밀번호는 이메일 형식이 아니어도 가입할 수 있다")
    void passwordDoesNotNeedEmailFormat() throws Exception {
        given(userService.signup(any()))
                .willReturn(new SignupResponse("1", "kim@delivery.com", "김배달", UserRole.CUSTOMER));

        mockMvc.perform(post("/api/v1/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY))
                .andExpect(status().isCreated());
    }

    @Test
    @DisplayName("이미 가입된 이메일이면 409와 DUPLICATE_EMAIL로 응답한다")
    void duplicateEmail() throws Exception {
        given(userService.signup(any())).willThrow(new BusinessException(ErrorCode.DUPLICATE_EMAIL));

        mockMvc.perform(post("/api/v1/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DUPLICATE_EMAIL"));
    }

    @Test
    @DisplayName("로그인에 성공하면 200과 accessToken을 응답한다")
    void loginSuccess() throws Exception {
        given(authService.login(any())).willReturn(new TokenResponse("access","refresh"));

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"kim@delivery.com","password":"pass1234!"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").value("access"))
                .andExpect(jsonPath("$.refreshToken").value("refresh"));
    }

    @Test
    @DisplayName("로그인 실패는 401과 INVALID_CREDENTIALS로 응답한다")
    void loginFail() throws Exception {
        given(authService.login(any())).willThrow(new BusinessException(ErrorCode.INVALID_CREDENTIALS));

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"kim@delivery.com","password":"wrong"}
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"));
    }
}
