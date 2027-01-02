package com.levelup.controller;

import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.levelup.entity.User;
import com.levelup.repository.UserRepository;
import com.levelup.service.CentralAuthClient;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:auth-api;DB_CLOSE_DELAY=-1;NON_KEYWORDS=VALUE",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.flyway.enabled=false",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureMockMvc
class AuthControllerTest {
    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository users;
    @MockBean private CentralAuthClient centralAuth;
    @MockBean private JwtDecoder jwtDecoder;

    private final Map<String, UUID> tokenSubjects = new ConcurrentHashMap<>();
    private final Map<String, List<String>> tokenRoles = new ConcurrentHashMap<>();
    private final Map<String, String> tokenAudiences = new ConcurrentHashMap<>();

    @BeforeEach
    void configureCentralSignupAndValidatedTokens() {
        tokenSubjects.clear();
        tokenRoles.clear();
        tokenAudiences.clear();
        when(centralAuth.registerLevelUpIdentity(anyString(), anyString()))
                .thenAnswer(invocation -> UUID.nameUUIDFromBytes(
                        invocation.<String>getArgument(0).getBytes(StandardCharsets.UTF_8)));
        when(jwtDecoder.decode(anyString())).thenAnswer(invocation -> {
            String value = invocation.getArgument(0);
            UUID centralSubject = tokenSubjects.get(value);
            if (centralSubject == null) throw new BadJwtException("Unrecognized test token");
            List<User> mapping = users.findAllByCentralSubject(centralSubject);
            if (mapping.size() != 1 || !mapping.getFirst().isEnabled()) {
                throw new BadJwtException("No enabled local mapping");
            }
            User local = mapping.getFirst();
            Instant now = Instant.now();
            return Jwt.withTokenValue(value)
                    .header("alg", "RS256")
                    .issuer("https://auth.example.com")
                    .subject(local.getId().toString())
                    .audience(List.of(tokenAudiences.get(value)))
                    .issuedAt(now)
                    .expiresAt(now.plusSeconds(300))
                    .claim("application", "LEVELUP")
                    .claim("central_subject", centralSubject.toString())
                    .claim("roles", tokenRoles.get(value))
                    .build();
        });
    }

    @Test
    void signupCreatesCentralIdentityThenMapsItToExistingLocalUuidWithoutPasswordHash() throws Exception {
        String email = "  Alex@Example.com ";
        UUID centralSubject = UUID.nameUUIDFromBytes("alex@example.com".getBytes(StandardCharsets.UTF_8));
        mockMvc.perform(post("/api/v1/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Alex","email":"%s","password":"securePass123","role":"LEVELUP_CATALOG_MANAGER"}
                                """.formatted(email)))
                .andExpect(status().isCreated())
                .andExpect(content().string(""));

        User user = users.findByEmail("alex@example.com").orElseThrow();
        assertNull(user.getPasswordHash());
        assertEquals(centralSubject, user.getCentralSubject());
        assertTrue(user.isEnabled());
        verify(centralAuth).registerLevelUpIdentity("alex@example.com", "securePass123");

        UUID localId = user.getId();
        String token = tokenFor(centralSubject, List.of("LEVELUP_USER"));
        mockMvc.perform(get("/api/v1/users/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(localId.toString()));
    }

    @Test
    void metricsAreAvailableOnlyToMappedLevelUpAdministrators() throws Exception {
        UUID centralSubject = UUID.randomUUID();
        User user = new User("Operations", "operations-" + centralSubject + "@example.com");
        user.setCentralSubject(centralSubject);
        users.saveAndFlush(user);

        mockMvc.perform(get("/actuator/prometheus")
                        .header("Authorization", "Bearer "
                                + tokenFor(centralSubject, List.of("LEVELUP_USER"))))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/actuator/prometheus")
                        .header("Authorization", "Bearer "
                                + tokenFor(centralSubject, List.of("LEVELUP_ADMIN"))))
                .andExpect(status().isOk());
    }

    @Test
    void existingLocalEmailRequiresExplicitAccountLinkingAndIsNotAutoMerged() throws Exception {
        String email = "legacy-" + UUID.randomUUID() + "@example.com";
        User legacy = users.save(new User("Legacy", email));

        mockMvc.perform(post("/api/v1/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Legacy","email":"%s","password":"securePass123"}
                                """.formatted(email)))
                .andExpect(status().isConflict());

        assertEquals(legacy.getId(), users.findByEmail(email).orElseThrow().getId());
        assertNull(users.findByEmail(email).orElseThrow().getCentralSubject());
        verifyNoInteractions(centralAuth);
    }

    @Test
    void signupRejectsInvalidInputAndPasswordsBelowCentralAuthMinimum() throws Exception {
        mockMvc.perform(post("/api/v1/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Alex","email":"not-an-email","password":"short"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("VALIDATION_ERROR"));
        verifyNoInteractions(centralAuth);
    }

    @Test
    void formerLocalLoginEndpointIsNoLongerAvailable() throws Exception {
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"alex@example.com","password":"securePass123"}
                                """))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void protectedEndpointRejectsMissingInvalidAndUnmappedSubjects() throws Exception {
        mockMvc.perform(get("/api/v1/workouts").param("userId", UUID.randomUUID().toString()))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/workouts")
                        .param("userId", UUID.randomUUID().toString())
                        .header("Authorization", "Bearer invalid"))
                .andExpect(status().isUnauthorized());
        User legacy = users.save(new User("Legacy", "legacy-" + UUID.randomUUID() + "@example.com"));
        assertNull(legacy.getCentralSubject());
        String unmapped = tokenFor(UUID.randomUUID(), List.of("LEVELUP_USER"));
        mockMvc.perform(get("/api/v1/workouts")
                        .param("userId", UUID.randomUUID().toString())
                        .header("Authorization", "Bearer " + unmapped))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void disabledLocalAccountCannotUseAnUnexpiredCentralToken() throws Exception {
        Account account = createAccount("Disabled", "disabled-" + UUID.randomUUID() + "@example.com");
        User user = users.findById(account.id()).orElseThrow();
        user.setEnabled(false);
        users.saveAndFlush(user);

        mockMvc.perform(get("/api/v1/users/me").header("Authorization", "Bearer " + account.token()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void authenticatedUserCannotReadOrCreateWorkoutsForAnotherUser() throws Exception {
        Account owner = createAccount("Owner", "owner-" + UUID.randomUUID() + "@example.com");
        Account other = createAccount("Other", "other-" + UUID.randomUUID() + "@example.com");
        var created = mockMvc.perform(post("/api/v1/workouts")
                        .header("Authorization", "Bearer " + owner.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"userId":"%s","workoutDate":"2026-11-05"}
                                """.formatted(owner.id())))
                .andExpect(status().isCreated())
                .andReturn();
        UUID workoutId = UUID.fromString(objectMapper.readTree(created.getResponse().getContentAsString())
                .get("id").asText());

        mockMvc.perform(get("/api/v1/workouts")
                        .param("userId", other.id().toString())
                        .header("Authorization", "Bearer " + owner.token()))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/v1/workouts")
                        .header("Authorization", "Bearer " + owner.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"userId":"%s","workoutDate":"2026-11-05"}
                                """.formatted(other.id())))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/workouts/" + workoutId)
                        .header("Authorization", "Bearer " + other.token()))
                .andExpect(status().isForbidden());
    }

    @Test
    void ordinaryLevelUpUserCannotManageCatalogButCatalogManagerCan() throws Exception {
        Account ordinary = createAccount("Ordinary", "ordinary-" + UUID.randomUUID() + "@example.com");
        String exercise = """
                {"name":"Test Squat","description":"Test","muscleGroup":"Legs","equipment":"Barbell",
                "movementType":"COMPOUND","compound":true}
                """;
        mockMvc.perform(post("/api/v1/exercises")
                        .header("Authorization", "Bearer " + ordinary.token())
                        .contentType(MediaType.APPLICATION_JSON).content(exercise))
                .andExpect(status().isForbidden());
        mockMvc.perform(put("/api/v1/exercises/" + UUID.randomUUID())
                        .header("Authorization", "Bearer " + ordinary.token())
                        .contentType(MediaType.APPLICATION_JSON).content(exercise))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete("/api/v1/exercises/" + UUID.randomUUID())
                        .header("Authorization", "Bearer " + ordinary.token()))
                .andExpect(status().isForbidden());

        Account manager = createAccount("Manager", "manager-" + UUID.randomUUID() + "@example.com");
        manager = manager.withToken(tokenFor(manager.centralSubject(), List.of("LEVELUP_CATALOG_MANAGER")));
        var result = mockMvc.perform(post("/api/v1/exercises")
                        .header("Authorization", "Bearer " + manager.token())
                        .contentType(MediaType.APPLICATION_JSON).content(exercise))
                .andExpect(status().isCreated())
                .andReturn();
        UUID exerciseId = UUID.fromString(objectMapper.readTree(result.getResponse().getContentAsString())
                .get("id").asText());

        mockMvc.perform(delete("/api/v1/exercises/" + exerciseId)
                        .header("Authorization", "Bearer " + manager.token()))
                .andExpect(status().isNoContent());
    }

    @Test
    void ssoCentralSubjectMapsToLocalIdAndRetainsOwnershipEnforcement() throws Exception {
        Account user = createAccount("SSO", "sso-" + UUID.randomUUID() + "@example.com");
        Account other = createAccount("Other", "other-" + UUID.randomUUID() + "@example.com");
        String ssoToken = tokenFor(user.centralSubject(), List.of("LEVELUP_USER"), "levelup-web");

        mockMvc.perform(get("/api/v1/workouts").param("userId", user.id().toString())
                        .header("Authorization", "Bearer " + ssoToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
        mockMvc.perform(get("/api/v1/workouts").param("userId", other.id().toString())
                        .header("Authorization", "Bearer " + ssoToken))
                .andExpect(status().isForbidden());
    }

    private Account createAccount(String name, String email) throws Exception {
        mockMvc.perform(post("/api/v1/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"%s","email":"%s","password":"securePass123"}
                                """.formatted(name, email)))
                .andExpect(status().isCreated());
        User user = users.findByEmail(email).orElseThrow();
        return new Account(user.getId(), email, user.getCentralSubject(),
                tokenFor(user.getCentralSubject(), List.of("LEVELUP_USER")));
    }

    private String tokenFor(UUID centralSubject, List<String> roles) {
        return tokenFor(centralSubject, roles, "LEVELUP");
    }

    private String tokenFor(UUID centralSubject, List<String> roles, String audience) {
        String token = UUID.randomUUID().toString();
        tokenSubjects.put(token, centralSubject);
        tokenRoles.put(token, roles);
        tokenAudiences.put(token, audience);
        return token;
    }

    private record Account(UUID id, String email, UUID centralSubject, String token) {
        Account withToken(String token) { return new Account(id, email, centralSubject, token); }
    }
}
