package ru.javarush.app.security.auth;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;
import ru.javarush.app.common.exception.InvalidRefreshTokenException;
import ru.javarush.app.common.exception.UserAlreadyExistException;
import ru.javarush.app.security.auth.dto.AuthRequestDTO;
import ru.javarush.app.security.auth.dto.AuthResponseDTO;
import ru.javarush.app.security.auth.dto.RegisterRequestDTO;
import ru.javarush.app.security.jwt.service.JwtService;
import ru.javarush.app.security.token.RefreshToken;
import ru.javarush.app.security.token.RefreshTokenRepository;
import ru.javarush.app.security.user.SecurityUser;
import ru.javarush.app.user.entity.User;
import ru.javarush.app.user.repository.UserRepository;

import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock private UserRepository userRepository;
    @Mock private RefreshTokenRepository refreshTokenRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private JwtService jwtService;
    @Mock private AuthenticationManager authManager;

    @InjectMocks
    private AuthService authService;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(authService, "refreshExpirationMillis", 600_000L);
    }

    @Test
    void register_WhenEmailIsNew_ShouldSaveUserAndIssueTokens() {
        RegisterRequestDTO request = new RegisterRequestDTO("Иван", "Ivan@Mail.ru ", "Password123!");

        when(userRepository.existsByEmail("ivan@mail.ru")).thenReturn(false);
        when(passwordEncoder.encode("Password123!")).thenReturn("encoded_pass");
        when(jwtService.generateAccessToken(any(User.class))).thenReturn("access_token");
        when(jwtService.generateRefreshToken(any(User.class))).thenReturn("refresh_token");

        AuthResponseDTO response = authService.register(request);

        assertEquals("access_token", response.accessToken());
        assertEquals("refresh_token", response.refreshToken());
        verify(userRepository).save(any(User.class));
        verify(refreshTokenRepository).save(any(RefreshToken.class));
    }

    @Test
    void register_WhenEmailExists_ShouldThrowUserAlreadyExistException() {
        RegisterRequestDTO request = new RegisterRequestDTO("Иван", "ivan@mail.ru", "Password123!");
        when(userRepository.existsByEmail("ivan@mail.ru")).thenReturn(true);

        assertThrows(UserAlreadyExistException.class, () -> authService.register(request));
        verify(userRepository, never()).save(any());
    }

    @Test
    void authenticate_WithValidCredentials_ShouldReturnTokens() {
        AuthRequestDTO request = new AuthRequestDTO("ivan@mail.ru", "Password123!");
        User user = new User("Иван", "ivan@mail.ru", "encoded_pass");
        SecurityUser securityUser = new SecurityUser(user);

        Authentication auth = mock(Authentication.class);
        when(auth.getPrincipal()).thenReturn(securityUser);
        when(authManager.authenticate(any(UsernamePasswordAuthenticationToken.class))).thenReturn(auth);
        when(jwtService.generateAccessToken(user)).thenReturn("access_token");
        when(jwtService.generateRefreshToken(user)).thenReturn("refresh_token");

        AuthResponseDTO response = authService.authenticate(request);

        assertEquals("access_token", response.accessToken());
        assertEquals("refresh_token", response.refreshToken());
        verify(refreshTokenRepository).save(any(RefreshToken.class));
    }

    @Test
    void refreshToken_WhenValid_ShouldRotateTokenAndReturnNewPair() {
        User user = new User("Иван", "ivan@mail.ru", "encoded_pass");
        RefreshToken savedToken = new RefreshToken("old_refresh", user, Instant.now().plusSeconds(300));

        when(refreshTokenRepository.findByToken("old_refresh")).thenReturn(Optional.of(savedToken));
        when(jwtService.isRefreshTokenValid(eq("old_refresh"), any(SecurityUser.class))).thenReturn(true);
        when(jwtService.generateAccessToken(user)).thenReturn("new_access");
        when(jwtService.generateRefreshToken(user)).thenReturn("new_refresh");

        AuthResponseDTO response = authService.refreshToken("old_refresh");

        assertEquals("new_access", response.accessToken());
        assertEquals("new_refresh", response.refreshToken());
        verify(refreshTokenRepository).delete(savedToken);
        verify(refreshTokenRepository).save(any(RefreshToken.class));
    }

    @Test
    void refreshToken_WhenNotFoundInDb_ShouldThrowInvalidRefreshTokenException() {
        when(refreshTokenRepository.findByToken("unknown")).thenReturn(Optional.empty());

        assertThrows(InvalidRefreshTokenException.class, () -> authService.refreshToken("unknown"));
    }
}