package org.sy.delivery.auth.jwt;

import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

/**
 * 요청 헤더의 JWT를 검증해, 유효하면 "누가 요청했는지"를 SecurityContext에 저장한다.
 * 토큰이 없거나 잘못됐으면 아무것도 저장하지 않고 넘긴다.
 * 그 요청이 로그인이 필요한 주소인지는 SecurityConfig가 판단해 401을 돌려준다.
 */
@Slf4j
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final String BEARER_PREFIX = "Bearer ";

    private final JwtProvider jwtProvider;

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {

        String header = request.getHeader(HttpHeaders.AUTHORIZATION);

        if (header != null && header.startsWith(BEARER_PREFIX)) {
            String token = header.substring(BEARER_PREFIX.length());
            try {
                AuthUser authUser = jwtProvider.parse(token);

                // Spring Security가 알아보는 "인증된 사용자" 객체로 감싼다
                UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                        authUser,                                                     // 누구인지
                        null,                                                         // 비밀번호 (토큰 인증이라 필요 없음)
                        List.of(new SimpleGrantedAuthority("ROLE_" + authUser.role().name()))  // 권한
                );
                SecurityContextHolder.getContext().setAuthentication(authentication);

            } catch (JwtException | IllegalArgumentException e) {
                // 위조·만료된 토큰. 응답은 SecurityConfig가 401로 처리하므로 여기서는 기록만 한다
                log.debug("유효하지 않은 JWT: {}", e.getMessage());
                SecurityContextHolder.clearContext();
            }
        }

        // 다음 필터로 넘긴다. 이 줄이 없으면 요청이 컨트롤러까지 가지 못한다
        filterChain.doFilter(request, response);
    }
}