package ru.javarush.app.security.auth;


import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.javarush.app.common.exception.InvalidRefreshTokenException;
import ru.javarush.app.common.exception.UserAlreadyExistException;
import ru.javarush.app.security.jwt.service.JwtService;
import ru.javarush.app.security.user.SecurityUser;
import ru.javarush.app.security.auth.dto.AuthRequestDTO;
import ru.javarush.app.security.auth.dto.AuthResponseDTO;
import ru.javarush.app.security.auth.dto.RegisterRequestDTO;
import ru.javarush.app.security.token.RefreshToken;
import ru.javarush.app.security.token.RefreshTokenRepository;
import ru.javarush.app.user.entity.User;
import ru.javarush.app.user.repository.UserRepository;

import java.time.Instant;

@Service
public class AuthService {
    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authManager;

    @Value("${spring.security.jwt.refresh-expiration}")
    private long refreshExpirationMillis;

    public AuthService(UserRepository userRepository,
                       RefreshTokenRepository refreshTokenRepository,
                       PasswordEncoder passwordEncoder,
                       JwtService jwtService,
                       AuthenticationManager authManager) {
        this.userRepository = userRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.authManager = authManager;
    }

    @Transactional
    public AuthResponseDTO register(RegisterRequestDTO request) {
        String email = request.email().trim().toLowerCase();
        if (userRepository.existsByEmail(email)) {
            log.warn("Попытка регистрации уже существующего email: {}", email);
            throw new UserAlreadyExistException(request.email());
        }
        User user = new User(
                request.name(),
                email,
                passwordEncoder.encode(request.password()));
        userRepository.save(user);
        log.info("Зарегистрирован новый пользователь: {}", email);
        return issueTokens(user);
    }

    @Transactional
    public AuthResponseDTO authenticate(AuthRequestDTO request) {
        String email = request.email().trim().toLowerCase();
        Authentication auth = authManager.authenticate(new UsernamePasswordAuthenticationToken(
                email,
                request.password()));
        SecurityUser securityUser = (SecurityUser) auth.getPrincipal();
        log.info("Пользователь {} успешно вошёл в систему", email);
        return issueTokens(securityUser.getUser());
    }

    @Transactional
    public AuthResponseDTO refreshToken(String rawRefreshToken) {
        RefreshToken savedToken = refreshTokenRepository.findByToken(rawRefreshToken)
                .orElseThrow(() -> new InvalidRefreshTokenException("Refresh token не найден"));

        User user = savedToken.getUser();
        SecurityUser securityUser = new SecurityUser(user);

        if (!jwtService.isRefreshTokenValid(rawRefreshToken, securityUser)) {
            refreshTokenRepository.delete(savedToken);
            throw new InvalidRefreshTokenException("Refresh token недействителен или истёк");
        }
        refreshTokenRepository.delete(savedToken);
        log.debug("Обновлена пара токенов (rotation) для пользователя: {}", user.getEmail());
        return issueTokens(user);
    }

    @Transactional
    public void logout(String rawRefreshToken) {
        refreshTokenRepository.deleteByToken(rawRefreshToken);
        log.debug("Выполнен выход из текущей сессии (logout)");
    }

    @Transactional
    public void logoutAll(User user) {
        refreshTokenRepository.deleteAllByUser(user);
        log.info("Пользователь {} завершил все активные сессии (logout-all)", user.getEmail());
    }

    private AuthResponseDTO issueTokens(User user) {
        String accessToken = jwtService.generateAccessToken(user);
        String refreshToken = jwtService.generateRefreshToken(user);
        RefreshToken tokenEntity = new RefreshToken(
                refreshToken,
                user,
                Instant.now().plusMillis(refreshExpirationMillis));
        refreshTokenRepository.save(tokenEntity);
        return new AuthResponseDTO(accessToken, refreshToken);
    }
}
