package org.sy.delivery.auth;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.sy.delivery.support.IntegrationTestSupport;
import org.sy.delivery.user.domain.UserRepository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 로그인 → 재발급 → 로그아웃 흐름을 실제 MySQL·Redis 위에서 확인한다.
 */
@SpringBootTest
@AutoConfigureMockMvc
class AuthTokenIntegrationTest extends IntegrationTestSupport {

    @Autowired
    MockMvc mockMvc;

    @Autowired
    UserRepository userRepository;

    @AfterEach
    void cleanUp() {
        userRepository.deleteAllInBatch();
    }

    @Test
    @DisplayName("Refresh Token으로 재발급하면 새 토큰 두 개를 받고, 새 Access Token으로 API를 쓸 수 있다")
    void reissueSuccess() throws Exception {
        Tokens tokens = signupAndLogin();

        String body = reissue(tokens.refreshToken())
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String newAccessToken = JsonPath.read(body, "$.accessToken");
        String newRefreshToken = JsonPath.read(body, "$.refreshToken");

        assertThat(newRefreshToken).isNotEqualTo(tokens.refreshToken());
        mockMvc.perform(get("/api/v1/users/me")
                        .header("Authorization", "Bearer " + newAccessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("kim@delivery.com"));
    }

    @Test
    @DisplayName("한 번 재발급에 쓴 Refresh Token은 다시 쓸 수 없다 (rotation)")
    void reusedRefreshTokenFails() throws Exception {
        Tokens tokens = signupAndLogin();
        reissue(tokens.refreshToken()).andExpect(status().isOk());

        reissue(tokens.refreshToken())
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_REFRESH_TOKEN"));
    }

    @Test
    @DisplayName("로그아웃하면 204이고, 그 Refresh Token으로는 재발급할 수 없다")
    void logoutThenReissueFails() throws Exception {
        Tokens tokens = signupAndLogin();

        mockMvc.perform(post("/api/v1/auth/logout")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(refreshBody(tokens.refreshToken())))
                .andExpect(status().isNoContent());

        reissue(tokens.refreshToken())
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_REFRESH_TOKEN"));
    }

    @Test
    @DisplayName("발급한 적 없는 Refresh Token으로 재발급하면 401이다")
    void unknownRefreshTokenFails() throws Exception {
        reissue("not-issued-token")
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_REFRESH_TOKEN"));
    }

    @Test
    @DisplayName("refreshToken이 비어 있으면 400이다")
    void blankRefreshTokenFails() throws Exception {
        reissue("")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"));
    }

    // ---- 도우미 ----

    private record Tokens(String accessToken, String refreshToken) {}

    private Tokens signupAndLogin() throws Exception {
        mockMvc.perform(post("/api/v1/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"kim@delivery.com","password":"pass1234!","name":"김배달","role":"CUSTOMER"}
                                """))
                .andExpect(status().isCreated());

        String body = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"kim@delivery.com","password":"pass1234!"}
                                """))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        return new Tokens(JsonPath.read(body, "$.accessToken"), JsonPath.read(body, "$.refreshToken"));
    }

    private org.springframework.test.web.servlet.ResultActions reissue(String refreshToken) throws Exception {
        return mockMvc.perform(post("/api/v1/auth/reissue")
                .contentType(MediaType.APPLICATION_JSON)
                .content(refreshBody(refreshToken)));
    }

    private String refreshBody(String refreshToken) {
        return "{\"refreshToken\":\"" + refreshToken + "\"}";
    }
}