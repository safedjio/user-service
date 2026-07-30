package com.safedjio.userservice.integration;

import com.safedjio.userservice.entity.User;
import com.safedjio.userservice.repository.UserRepository;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
public class UserControllerTest {

    private static final String JWT_SECRET =
            "404E635266556A586E3272357538782F413F4428472B4B6250645367566B5970";
    private static final SecretKey SIGNING_KEY =
            Keys.hmacShaKeyFor(JWT_SECRET.getBytes(StandardCharsets.UTF_8));

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:15-alpine");

    @Container
    @ServiceConnection(name = "redis")
    static GenericContainer<?> redis = new GenericContainer<>("redis:alpine").withExposedPorts(6379);

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @BeforeEach
    void setUp() {
        userRepository.deleteAll();
    }

    private static String token(Long userId, String role) {
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(String.valueOf(userId))
                .claim("role", role)
                .claim("type", "access")
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(15, ChronoUnit.MINUTES)))
                .signWith(SIGNING_KEY)
                .compact();
    }

    private static String bearer(Long userId, String role) {
        return "Bearer " + token(userId, role);
    }

    private Long createUser(String email) throws Exception {
        String userJson = """
                {
                    "name": "Ivan",
                    "surname": "Ivanov",
                    "email": "%s",
                    "birthDate": "1990-01-01",
                    "active": true
                }
                """.formatted(email);

        mockMvc.perform(post("/api/v1/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(userJson))
                .andExpect(status().isCreated());

        return userRepository.findAll().stream()
                .filter(u -> u.getEmail().equals(email))
                .findFirst()
                .map(User::getId)
                .orElseThrow();
    }

    @Test
    void createUser_isPublic_noTokenRequired() throws Exception {
        String userJson = """
                {
                    "name": "Ivan",
                    "surname": "Ivanov",
                    "email": "ivan@example.com",
                    "birthDate": "1990-01-01",
                    "active": true
                }
                """;

        mockMvc.perform(post("/api/v1/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(userJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("ivan@example.com"));
    }

    @Test
    void getUser_withoutToken_isUnauthorized() throws Exception {
        Long id = createUser("no-token@example.com");

        mockMvc.perform(get("/api/v1/users/" + id))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void getUser_asSelf_returnsOwnProfile() throws Exception {
        Long id = createUser("self@example.com");

        mockMvc.perform(get("/api/v1/users/" + id)
                        .header("Authorization", bearer(id, "USER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Ivan"));
    }

    @Test
    void getUser_asDifferentUser_isForbidden() throws Exception {
        Long id = createUser("victim@example.com");

        mockMvc.perform(get("/api/v1/users/" + id)
                        .header("Authorization", bearer(id + 999, "USER")))
                .andExpect(status().isForbidden());
    }

    @Test
    void getUser_asAdmin_canAccessAnyUser() throws Exception {
        Long id = createUser("admin-view@example.com");

        mockMvc.perform(get("/api/v1/users/" + id)
                        .header("Authorization", bearer(999L, "ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Ivan"));
    }

    @Test
    void getUser_notFound_asAdmin_returns404() throws Exception {
        mockMvc.perform(get("/api/v1/users/999999")
                        .header("Authorization", bearer(1L, "ADMIN")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    void listUsers_asAdmin_isAllowed() throws Exception {
        createUser("list1@example.com");

        mockMvc.perform(get("/api/v1/users")
                        .header("Authorization", bearer(1L, "ADMIN")))
                .andExpect(status().isOk());
    }

    @Test
    void listUsers_asRegularUser_isForbidden() throws Exception {
        mockMvc.perform(get("/api/v1/users")
                        .header("Authorization", bearer(1L, "USER")))
                .andExpect(status().isForbidden());
    }

    @Test
    void updateUser_asSelf_isAllowed() throws Exception {
        Long id = createUser("update-self@example.com");
        String updateJson = """
                {
                    "name": "Petr",
                    "surname": "Petrov",
                    "email": "update-self@example.com",
                    "birthDate": "1990-01-01",
                    "active": true
                }
                """;

        mockMvc.perform(put("/api/v1/users/" + id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateJson)
                        .header("Authorization", bearer(id, "USER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Petr"));
    }

    @Test
    void updateUser_asDifferentUser_isForbidden() throws Exception {
        Long id = createUser("update-victim@example.com");
        String updateJson = """
                {
                    "name": "Petr",
                    "surname": "Petrov",
                    "email": "update-victim@example.com",
                    "birthDate": "1990-01-01",
                    "active": true
                }
                """;

        mockMvc.perform(put("/api/v1/users/" + id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateJson)
                        .header("Authorization", bearer(id + 999, "USER")))
                .andExpect(status().isForbidden());
    }

    @Test
    void changeUserStatus_asAdmin_isAllowed() throws Exception {
        Long id = createUser("status@example.com");

        mockMvc.perform(patch("/api/v1/users/" + id + "/status")
                        .param("active", "false")
                        .header("Authorization", bearer(1L, "ADMIN")))
                .andExpect(status().isNoContent());
    }

    @Test
    void changeUserStatus_asRegularUser_isForbidden() throws Exception {
        Long id = createUser("status-user@example.com");

        mockMvc.perform(patch("/api/v1/users/" + id + "/status")
                        .param("active", "false")
                        .header("Authorization", bearer(id, "USER")))
                .andExpect(status().isForbidden());
    }
}