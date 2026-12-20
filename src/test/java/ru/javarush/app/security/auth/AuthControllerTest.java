package ru.javarush.app.security.auth;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import ru.javarush.app.common.exception.GlobalExceptionHandler;
import ru.javarush.app.common.exception.InvalidRefreshTokenException;
import ru.javarush.app.common.exception.UserAlreadyExistException;
import ru.javarush.app.security.auth.dto.AuthRequestDTO;
import ru.javarush.app.security.auth.dto.AuthResponseDTO;
import ru.javarush.app.security.auth.dto.RefreshRequestDTO;
import ru.javarush.app.security.auth.dto.RegisterRequestDTO;
import ru.javarush.app.security.jwt.service.JwtService;
import ru.javarush.app.security.user.CustomUserDetailService;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(AuthController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(GlobalExceptionHandler.class)
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private AuthService authService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private CustomUserDetailService customUserDetailService;

    @Test
    void login_WithValidCredentials_ShouldReturn200AndTokens() throws Exception {
        AuthRequestDTO request = new AuthRequestDTO("ivan@mail.ru", "password123");
        AuthResponseDTO response = new AuthResponseDTO("access.jwt.token", "refresh.jwt.token");

        when(authService.authenticate(any(AuthRequestDTO.class))).thenReturn(response);

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").value("access.jwt.token"))
                .andExpect(jsonPath("$.refreshToken").value("refresh.jwt.token"));
    }

    @Test
    void login_WithBadCredentials_ShouldReturn401() throws Exception {
        AuthRequestDTO request = new AuthRequestDTO("ivan@mail.ru", "wrong_password");

        when(authService.authenticate(any())).thenThrow(new BadCredentialsException("Bad credentials"));

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.message").value("Неверный email или пароль"));
    }

    @Test
    void register_WhenEmailExists_ShouldReturn409() throws Exception {
        RegisterRequestDTO request = new RegisterRequestDTO("Иван", "ivan@mail.ru", "Password123!");

        when(authService.register(any())).thenThrow(new UserAlreadyExistException("ivan@mail.ru"));

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void refresh_WithInvalidToken_ShouldReturn401() throws Exception {
        RefreshRequestDTO request = new RefreshRequestDTO("expired.refresh.token");

        when(authService.refreshToken("expired.refresh.token"))
                .thenThrow(new InvalidRefreshTokenException("Refresh token не найден"));

        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.message").value("Refresh token не найден"));
    }
}