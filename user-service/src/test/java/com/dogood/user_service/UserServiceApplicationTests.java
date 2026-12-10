package com.dogood.user_service;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
class UserServiceApplicationTests {

    @LocalServerPort
    private int port;

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private PasswordEncoder passwordEncoder;

	@Test
	void contextLoads() {
	}

    @Test
    @Transactional
    void registersDonorAndRejectsDuplicateEmail() throws Exception {
        String email = UUID.randomUUID() + "@example.com";
        String request = """
                {"fullName":"Test Donor","email":"%s","password":"test-password","role":"ADMIN"}
                """.formatted(email);

        mvc.perform(post("/api/users/register").contentType("application/json").content(request))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.userId").isNumber())
                .andExpect(jsonPath("$.passwordHash").doesNotExist());

        String hash = jdbc.queryForObject("""
                SELECT password_hash FROM users WHERE email = ? AND role = 'DONOR' AND status = 'ACTIVE'
                """, String.class, email);
        assertTrue(passwordEncoder.matches("test-password", hash));

        mvc.perform(post("/api/users/register").contentType("application/json").content(request))
                .andExpect(status().isConflict());
    }

    @Test
    void rejectsInvalidRegistration() throws Exception {
        mvc.perform(post("/api/users/register").contentType("application/json").content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void returnsConflictForDuplicateRegistrationOverHttp() throws Exception {
        String email = UUID.randomUUID() + "@example.com";
        String body = """
                {"fullName":"Test Donor","email":"%s","password":"test-password"}
                """.formatted(email);
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/users/register"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();

        try (HttpClient client = HttpClient.newHttpClient()) {
            assertEquals(201, client.send(request, HttpResponse.BodyHandlers.discarding()).statusCode());
            assertEquals(409, client.send(request, HttpResponse.BodyHandlers.discarding()).statusCode());
        } finally {
            jdbc.update("DELETE FROM users WHERE email = ?", email);
        }
    }

}
