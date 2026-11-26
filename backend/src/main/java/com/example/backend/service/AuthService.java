package com.example.backend.service;

import com.example.backend.dto.request.AuthRequestDto;
import com.example.backend.dto.response.AuthResponseDto;
import com.example.backend.exception.ErrorCode;
import com.example.backend.exception.InvalidException;
import com.example.backend.mapper.AuthMapper;
import com.example.backend.model.Role;
import com.example.backend.model.User;
import com.example.backend.model.enums.Status;
import com.example.backend.repository.RoleRepository;
import com.example.backend.repository.UserRepository;
import com.example.backend.security.detail.UserDetailService;
import com.example.backend.util.JwtUtil;
import jakarta.servlet.http.HttpServletResponse;
import com.example.backend.exception.AccountLockedException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.authentication.builders.AuthenticationManagerBuilder;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AuthService {
    private static final int MAX_FAILED_ATTEMPTS = 5;
    private static final int LOCKOUT_DURATION_MINUTES = 15;

    private final UserRepository userRepository;
    private final AuthenticationManagerBuilder authenticationManagerBuilder;
    private final JwtUtil jwtUtil;
    private final CacheService cacheService;
    private final AuthMapper authMapper;
    private final PasswordEncoder passwordEncoder;
    private final UserDetailService userDetailService;
    private final RoleRepository roleRepository;

    public AuthResponseDto.Me me(String uuid) {
        User user = userRepository.findByUuid(uuid).orElseThrow(() -> new InvalidException(ErrorCode.ACCOUNT_NOT_FOUND));
        return authMapper.toMe(user);
    }

    @Transactional(noRollbackFor = {AccountLockedException.class, BadCredentialsException.class})
    public AuthResponseDto.info login(AuthRequestDto.Login login, HttpServletResponse response) {
        String identifier = login.getIdentifier();
        if (identifier == null || identifier.isBlank()) {
            identifier = login.getUsername();
        }

        // 1. Tìm kiếm User theo username hoặc email
        Optional<User> userOpt = userRepository.findByUsername(identifier);
        if (userOpt.isEmpty()) {
            userOpt = userRepository.findByEmail(identifier);
        }

        User user = userOpt.orElse(null);

        // 2. Nếu tìm thấy user, kiểm tra xem tài khoản có đang bị khóa hay không
        if (user != null) {
            if (user.isAccountLocked()) {
                throw new AccountLockedException(user.getLockoutExpiration());
            } else if (user.getLockoutExpiration() != null) {
                // Thời gian khóa 15 phút đã trôi qua -> tự động mở khóa
                user.setLockoutExpiration(null);
                user.setFailedLoginAttempts(0);
                userRepository.save(user);
            }
        }

        // 3. Thực hiện xác thực thông tin đăng nhập
        Authentication authentication;
        try {
            UsernamePasswordAuthenticationToken authenticationToken = new UsernamePasswordAuthenticationToken(
                    user != null ? user.getUsername() : identifier,
                    login.getPassword()
            );
            authentication = authenticationManagerBuilder.getObject().authenticate(authenticationToken);
        } catch (BadCredentialsException ex) {
            if (user != null) {
                int attempts = user.getFailedLoginAttempts() + 1;
                user.setFailedLoginAttempts(attempts);
                if (attempts >= MAX_FAILED_ATTEMPTS) {
                    LocalDateTime lockUntil = LocalDateTime.now().plusMinutes(LOCKOUT_DURATION_MINUTES);
                    user.setLockoutExpiration(lockUntil);
                    userRepository.save(user);
                    throw new AccountLockedException(lockUntil);
                } else {
                    userRepository.save(user);
                    int remaining = MAX_FAILED_ATTEMPTS - attempts;
                    throw new BadCredentialsException(String.format("Invalid password. You have %d attempt(s) remaining before your account is locked for 15 minutes.", remaining));
                }
            }
            throw ex;
        }

        // 4. Nếu qua được authenticate mà chưa tìm thấy user (chủ yếu trong mock test)
        if (user == null) {
            user = userRepository.findByUsername(identifier)
                    .orElseThrow(() -> new InvalidException(ErrorCode.ACCOUNT_NOT_FOUND));
        }

        // 5. Đăng nhập thành công -> Reset số lần đăng nhập sai
        if (user.getFailedLoginAttempts() > 0 || user.getLockoutExpiration() != null) {
            user.setFailedLoginAttempts(0);
            user.setLockoutExpiration(null);
            userRepository.save(user);
        }

        if (user.getStatus() == Status.INACTIVE) throw new InvalidException(ErrorCode.ACCOUNT_INACTIVE);
        SecurityContextHolder.getContext().setAuthentication(authentication);
        String accessToken = jwtUtil.generateAccessToken(user.getUuid(), authentication);
        String refreshToken = jwtUtil.generateRefreshToken(user.getUuid(), authentication);
        ResponseCookie cookie = ResponseCookie.from("refresh_token", refreshToken)
                .httpOnly(true)
                .secure(true)
                .path("/")
                .maxAge(7 * 24 * 60 * 60)
                .sameSite("None")
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
        cacheService.saveRefreshToken(user.getUuid(), refreshToken);
        return authMapper.toInfoResponse(user, accessToken);
    }

    @Transactional
    public AuthResponseDto.Me register(AuthRequestDto.Register register) {
        if (userRepository.existsByEmail(register.getUsername()) || userRepository.existsByUsername(register.getUsername()))
            throw new InvalidException(ErrorCode.CONFLICT_ACCOUNT);
        Set<Role> roles = register.getRoles().stream()
                .map(roleName -> {
                    if ("admin".equalsIgnoreCase(roleName)) {
                        throw new InvalidException(ErrorCode.ROLE_NOT_FOUND);
                    }
                    return roleRepository.findByName(roleName)
                            .orElseThrow(() -> new InvalidException(ErrorCode.ROLE_NOT_FOUND));
                })
                .collect(Collectors.toSet());

        User user = new User();
        user.setUsername(register.getUsername());
        user.setPassword(passwordEncoder.encode(register.getPassword()));
        user.setFullName(register.getFullName());
        user.setEmail(register.getEmail());
        user.setPhone(register.getPhone());
        user.setRoles(roles);
        
        userRepository.save(user);
        return authMapper.toMe(user);
    }

    public AuthResponseDto.RefreshToken refreshAccessToken(String refreshToken) {
        Jwt jwt;
        try {
            jwt = jwtUtil.verifyToken(refreshToken);

            if (!"refresh_token".equals(jwt.getClaim("type").toString())) {
                throw new InvalidException(ErrorCode.UNAUTHORIZED_REFRESH_TOKEN);
            }

        } catch (Exception e) {
            throw new InvalidException(ErrorCode.UNAUTHORIZED_REFRESH_TOKEN);
        }
        String uuid = jwt.getSubject();
        User user = userRepository.findByUuid(uuid).orElseThrow(() -> new InvalidException(ErrorCode.ACCOUNT_NOT_FOUND));
        if (user.getStatus() == Status.INACTIVE) throw new InvalidException(ErrorCode.ACCOUNT_INACTIVE);
        UserDetails userDetails = userDetailService.loadUserByUsername(user.getUsername());
        Authentication authentication = new UsernamePasswordAuthenticationToken(userDetails, null, userDetails.getAuthorities());
        AuthResponseDto.RefreshToken accessToken = new AuthResponseDto.RefreshToken();
        accessToken.setAccessToken(jwtUtil.generateAccessToken(uuid, authentication));
        return accessToken;
    }
}