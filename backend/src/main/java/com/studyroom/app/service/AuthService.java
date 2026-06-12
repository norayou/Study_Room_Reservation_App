package com.studyroom.app.service;

import com.studyroom.app.dto.AuthResponse;
import com.studyroom.app.dto.LoginRequest;
import com.studyroom.app.dto.RegisterRequest;
import com.studyroom.app.entity.User;
import com.studyroom.app.exception.BusinessException;
import com.studyroom.app.repository.UserRepository;
import com.studyroom.app.security.AuthUtils;
import com.studyroom.app.security.JwtTokenProvider;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 账号注册、登录与 JWT 签发。 */
@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;

    public AuthService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtTokenProvider jwtTokenProvider
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenProvider = jwtTokenProvider;
    }

    @Transactional
    /** 校验账号唯一性、加密密码并签发 Token。 */
    public AuthResponse register(RegisterRequest request) {
        String account = request.getAccount().trim();
        validateAccount(account);
        if (userRepository.existsByAccount(account)) {
            throw new BusinessException("账号已存在");
        }
        User user = new User();
        user.setAccount(account);
        user.setDisplayName(request.getDisplayName().trim());
        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        userRepository.save(user);
        String token = jwtTokenProvider.generateToken(user.getId(), user.getAccount(), user.getRole());
        String displayName = user.getDisplayName();
        if (displayName == null || displayName.isBlank()) {
            displayName = user.getAccount();
        }
        return new AuthResponse(token, user.getId(), user.getAccount(), displayName, user.getRole().name());
    }

    /** 校验密码并签发 Token。 */
    public AuthResponse login(LoginRequest request) {
        User user = userRepository.findByAccount(request.getAccount())
                .orElseThrow(() -> new BusinessException("账号或密码错误"));
        if (!passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            throw new BusinessException("账号或密码错误");
        }
        String token = jwtTokenProvider.generateToken(user.getId(), user.getAccount(), user.getRole());
        String displayName = user.getDisplayName();
        if (displayName == null || displayName.isBlank()) {
            displayName = user.getAccount();
        }
        return new AuthResponse(token, user.getId(), user.getAccount(), displayName, user.getRole().name());
    }

    /** 在 Access Token 仍有效时签发新 Token，延长会话（无需 Refresh Token 表）。 */
    public AuthResponse refresh() {
        Long userId = AuthUtils.currentUserId();
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException("用户不存在"));
        String token = jwtTokenProvider.generateToken(user.getId(), user.getAccount(), user.getRole());
        String displayName = user.getDisplayName();
        if (displayName == null || displayName.isBlank()) {
            displayName = user.getAccount();
        }
        return new AuthResponse(token, user.getId(), user.getAccount(), displayName, user.getRole().name());
    }

    /** 手机号 11 位或学号 6–64 位校验。 */
    private void validateAccount(String account) {
        if (account.matches("\\d+")) {
            if (!account.matches("1\\d{10}")) {
                throw new BusinessException("手机号须为11位数字，且以1开头");
            }
        } else if (account.length() < 6) {
            throw new BusinessException("学号至少6位");
        } else if (account.length() > 64) {
            throw new BusinessException("账号最多64位");
        }
    }
}
