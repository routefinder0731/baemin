package org.sy.baemin.auth.service;

import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.sy.baemin.auth.dto.LoginRequest;
import org.sy.baemin.auth.dto.LoginResponse;
import org.sy.baemin.auth.jwt.JwtProvider;
import org.sy.baemin.common.BusinessException;
import org.sy.baemin.common.ErrorCode;
import org.sy.baemin.user.domain.User;
import org.sy.baemin.user.domain.UserRepository;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AuthService {

    // 필요한 것 세가지 주입받기 : 회원 리포지토리, 비밀번호 비교 도구, 토큰 발급기
    private final JwtProvider jwtProvider;
    private final PasswordEncoder passwordEncoder;
    private final UserRepository userRepository;

    public LoginResponse login(LoginRequest request) {

        // 이메일 혹은 비번의 틀림을 알 수 없도록 응답 처리
        User user = userRepository.findByEmail(request.email())
                .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_CREDENTIALS));

        if (!passwordEncoder.matches(request.password(), user.getPassword())) {
            throw new BusinessException(ErrorCode.INVALID_CREDENTIALS);
        }

        String token = jwtProvider.createAccessToken(user.getId(), user.getRole());
        return new LoginResponse(token);
    }
}
