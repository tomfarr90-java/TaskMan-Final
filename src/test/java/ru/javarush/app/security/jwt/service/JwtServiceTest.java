package ru.javarush.app.security.jwt.service;

import static org.junit.jupiter.api.Assertions.*;

import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.security.SignatureException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import ru.javarush.app.security.user.SecurityUser;
import ru.javarush.app.user.entity.User;


class JwtServiceTest {

    private JwtService jwtService;
    private SecurityUser securityUser;

    // Валидный 256-битный секрет в Base64
    private static final String TEST_SECRET = "404E635266556A586E3272357538782F413F4428472B4B6250645367566B5970";

    @BeforeEach
    void setUp() {
        jwtService = new JwtService();
        ReflectionTestUtils.setField(jwtService, "jwtSecret", TEST_SECRET);
        ReflectionTestUtils.setField(jwtService, "accessExpiration", 60_000L);  // 1 минута
        ReflectionTestUtils.setField(jwtService, "refreshExpiration", 300_000L); // 5 минут

        User user = new User("Тест", "test@mail.ru", "password");
        securityUser = new SecurityUser(user);
    }

    @Test
    void generateAccessToken_ShouldCreateValidAccessToken() {
        String token = jwtService.generateAccessToken(securityUser);

        assertNotNull(token);
        assertEquals("test@mail.ru", jwtService.extractUsername(token));
        assertTrue(jwtService.isAccessTokenValid(token, securityUser));
        assertFalse(jwtService.isRefreshTokenValid(token, securityUser)); // access не должен подходить как refresh
    }

    @Test
    void generateRefreshToken_ShouldCreateValidRefreshToken() {
        String token = jwtService.generateRefreshToken(securityUser);

        assertNotNull(token);
        assertTrue(jwtService.isRefreshTokenValid(token, securityUser));
        assertFalse(jwtService.isAccessTokenValid(token, securityUser)); // refresh не должен подходить как access
    }

    @Test
    void isAccessTokenValid_WhenTokenExpired_ShouldReturnFalse() {
        ReflectionTestUtils.setField(jwtService, "accessExpiration", -1000L); // уже истёк
        String expiredToken = jwtService.generateAccessToken(securityUser);

        assertFalse(jwtService.isAccessTokenValid(expiredToken, securityUser));
        assertThrows(ExpiredJwtException.class, () -> jwtService.extractUsername(expiredToken));
    }

    @Test
    void isAccessTokenValid_WhenTokenTampered_ShouldReturnFalse() {
        String validToken = jwtService.generateAccessToken(securityUser);
        String tamperedToken = validToken.substring(0, validToken.length() - 2) + "xx";

        assertFalse(jwtService.isAccessTokenValid(tamperedToken, securityUser));
        assertThrows(SignatureException.class, () -> jwtService.extractUsername(tamperedToken));
    }
}