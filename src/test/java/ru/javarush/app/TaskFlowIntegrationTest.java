package ru.javarush.app;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import ru.javarush.app.security.auth.dto.AuthResponseDTO;
import ru.javarush.app.security.auth.dto.RegisterRequestDTO;
import ru.javarush.app.task.dto.TaskRequestDTO;

import java.time.LocalDate;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
@TestPropertySource(properties = {
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.sql.init.mode=never",
        "spring.security.jwt.secret=404E635266556A586E3272357538782F413F4428472B4B6250645367566B5970",
        "spring.security.jwt.access-expiration=60000",
        "spring.security.jwt.refresh-expiration=300000"
})
class TaskFlowIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:15-alpine");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void fullUserJourney_RegisterCreateTaskAndIsolateBetweenUsers() throws Exception {
        // 1. Запрос без токена должен отклоняться (401/403)
        mockMvc.perform(get("/api/tasks"))
                .andExpect(status().isUnauthorized());

        // 2. Регистрируем Пользователя 1
        RegisterRequestDTO user1 = new RegisterRequestDTO("User One", "user1@test.com", "Password123!");
        MvcResult reg1Result = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(user1)))
                .andExpect(status().isOk())
                .andReturn();

        AuthResponseDTO tokens1 = objectMapper.readValue(
                reg1Result.getResponse().getContentAsString(), AuthResponseDTO.class);

        // 3. Пользователь 1 создаёт задачу
        TaskRequestDTO newTask = new TaskRequestDTO("Личная задача User 1", "Секрет", LocalDate.now().plusDays(2));
        mockMvc.perform(post("/api/tasks")
                        .header("Authorization", "Bearer " + tokens1.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(newTask)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("Личная задача User 1"));

        // 4. Регистрируем Пользователя 2
        RegisterRequestDTO user2 = new RegisterRequestDTO("User Two", "user2@test.com", "Password123!");
        MvcResult reg2Result = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(user2)))
                .andExpect(status().isOk())
                .andReturn();

        AuthResponseDTO tokens2 = objectMapper.readValue(
                reg2Result.getResponse().getContentAsString(), AuthResponseDTO.class);

        // 5. Пользователь 2 запрашивает список задач и видит 0 задач (чужие скрыты!)
        mockMvc.perform(get("/api/tasks")
                        .header("Authorization", "Bearer " + tokens2.accessToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(0));

        // 6. Пользователь 1 видит свою 1 задачу в статистике
        mockMvc.perform(get("/api/tasks/stats")
                        .header("Authorization", "Bearer " + tokens1.accessToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalTasks").value(1));
    }
}
