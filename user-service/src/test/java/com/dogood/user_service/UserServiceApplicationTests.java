package com.dogood.user_service;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.Locale;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@Import(UserServiceApplicationTests.TokenCheckController.class)
class UserServiceApplicationTests {

    @LocalServerPort
    private int port;

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtDecoder jwtDecoder;

    @Autowired
    private JwtEncoder jwtEncoder;

    @DynamicPropertySource
    static void jwtProperties(DynamicPropertyRegistry registry) {
        byte[] secret = new byte[32];
        new SecureRandom().nextBytes(secret);
        String encodedSecret = Base64.getEncoder().encodeToString(secret);
        registry.add("dogood.jwt.secret", () -> encodedSecret);
    }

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

    @Test
    void verifiesLoginAndProfileOverHttp() throws Exception {
        String email = UUID.randomUUID() + "@example.com";
        String loginPath = "/api/users/login";
        String correctCredentials = """
                {"email":"%s","password":"test-password"}
                """.formatted(email.toUpperCase(Locale.ROOT));

        try (HttpClient client = HttpClient.newHttpClient()) {
            assertEquals(201, postJson(client, "/api/users/register", """
                    {"fullName":"Test Donor","email":"%s","password":"test-password","phone":"5550100"}
                    """.formatted(email)).statusCode());

            HttpResponse<String> success = postJson(client, loginPath, correctCredentials);
            assertEquals(200, success.statusCode());
            assertEquals("no-store", success.headers().firstValue("Cache-Control").orElseThrow());
            assertEquals("Bearer", JsonPath.read(success.body(), "$.tokenType"));
            assertEquals(900, ((Number) JsonPath.read(success.body(), "$.expiresIn")).intValue());

            String token = JsonPath.read(success.body(), "$.accessToken");
            var jwt = jwtDecoder.decode(token);
            Long userId = jdbc.queryForObject("SELECT user_id FROM users WHERE email = ?", Long.class, email);
            assertEquals(userId.toString(), jwt.getSubject());
            assertEquals("DONOR", jwt.getClaimAsString("role"));
            assertEquals(Duration.ofMinutes(15), Duration.between(jwt.getIssuedAt(), jwt.getExpiresAt()));

            URI authorityCheckUri = URI.create("http://localhost:" + port + "/test/token-check");
            HttpResponse<String> authenticated = client.send(HttpRequest.newBuilder(authorityCheckUri)
                    .header("Authorization", "Bearer " + token).build(), HttpResponse.BodyHandlers.ofString());
            assertEquals(200, authenticated.statusCode());
            assertEquals(userId.toString(), JsonPath.read(authenticated.body(), "$.userId"));
            List<String> authorities = JsonPath.read(authenticated.body(), "$.authorities");
            assertTrue(authorities.contains("ROLE_DONOR"));

            URI protectedUri = URI.create("http://localhost:" + port + "/api/users/me");
            HttpRequest profileRequest = HttpRequest.newBuilder(protectedUri)
                    .header("Authorization", "Bearer " + token).build();
            HttpResponse<String> profile = client.send(profileRequest, HttpResponse.BodyHandlers.ofString());
            assertEquals(200, profile.statusCode());
            assertEquals("no-store", profile.headers().firstValue("Cache-Control").orElseThrow());
            Map<String, Object> profileFields = JsonPath.read(profile.body(), "$");
            assertEquals(Set.of("userId", "fullName", "email", "phone", "role", "status"), profileFields.keySet());
            assertEquals(userId.longValue(), ((Number) profileFields.get("userId")).longValue());
            assertEquals("Test Donor", profileFields.get("fullName"));
            assertEquals(email, profileFields.get("email"));
            assertEquals("5550100", profileFields.get("phone"));
            assertEquals("DONOR", profileFields.get("role"));
            assertEquals("ACTIVE", profileFields.get("status"));

            assertEquals(401, client.send(HttpRequest.newBuilder(protectedUri).build(),
                    HttpResponse.BodyHandlers.discarding()).statusCode());

            int signatureStart = token.lastIndexOf('.') + 1;
            char different = token.charAt(signatureStart) == 'A' ? 'B' : 'A';
            String tampered = token.substring(0, signatureStart) + different + token.substring(signatureStart + 1);
            assertEquals(401, client.send(HttpRequest.newBuilder(protectedUri)
                    .header("Authorization", "Bearer " + tampered).build(),
                    HttpResponse.BodyHandlers.discarding()).statusCode());

            Instant now = Instant.now();
            JwtClaimsSet expiredClaims = JwtClaimsSet.builder()
                    .claims(claims -> claims.putAll(jwt.getClaims()))
                    .issuedAt(now.minus(Duration.ofMinutes(20)))
                    .expiresAt(now.minus(Duration.ofMinutes(5)))
                    .build();
            String expired = jwtEncoder.encode(JwtEncoderParameters.from(
                    JwsHeader.with(MacAlgorithm.HS256).build(), expiredClaims)).getTokenValue();
            assertEquals(401, client.send(HttpRequest.newBuilder(protectedUri)
                    .header("Authorization", "Bearer " + expired).build(),
                    HttpResponse.BodyHandlers.discarding()).statusCode());
            assertEquals(401, postJson(client, loginPath, """
                    {"email":"%s","password":"wrong-password"}
                    """.formatted(email)).statusCode());
            assertEquals(401, postJson(client, loginPath, """
                    {"email":"unknown-%s","password":"test-password"}
                    """.formatted(email)).statusCode());
            assertEquals(400, postJson(client, loginPath, "{}").statusCode());

            jdbc.update("UPDATE users SET status = 'INACTIVE' WHERE email = ?", email);
            assertEquals(401, postJson(client, loginPath, correctCredentials).statusCode());
            assertEquals(401, client.send(profileRequest, HttpResponse.BodyHandlers.discarding()).statusCode());
        } finally {
            jdbc.update("DELETE FROM users WHERE email = ?", email);
        }
    }

    private HttpResponse<String> postJson(HttpClient client, String path, String body) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();
        return client.send(request, HttpResponse.BodyHandlers.ofString());
    }

    @RestController
    static class TokenCheckController {
        @GetMapping("/test/token-check")
        Map<String, Object> tokenCheck(Authentication authentication) {
            return Map.of("userId", authentication.getName(), "authorities", authentication.getAuthorities()
                    .stream().map(GrantedAuthority::getAuthority).toList());
        }
    }
}
