package com.nikita.cosmocats.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.tomakehurst.wiremock.client.WireMock;
import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
import com.nikita.cosmocats.TestcontainersConfiguration;
import com.nikita.cosmocats.dto.CategoryCreateRequest;
import com.nikita.cosmocats.dto.ProductCreateRequest;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Date;
import java.util.List;

import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class SecurityJwksIT {

    private static final String TEST_API_KEY = "test-cosmo-api-key";

    @RegisterExtension
    static WireMockExtension wireMock = WireMockExtension.newInstance()
            .options(wireMockConfig().dynamicPort())
            .build();

    private static final RSAKey TRUSTED_KEY;
    private static final RSAKey UNTRUSTED_KEY;

    static {
        try {
            TRUSTED_KEY = new RSAKeyGenerator(2048).keyID("cosmocats-test-key").generate();
            UNTRUSTED_KEY = new RSAKeyGenerator(2048).keyID("evil-key").generate();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    @DynamicPropertySource
    static void configureSecurity(DynamicPropertyRegistry registry) {
        registry.add("spring.security.oauth2.resourceserver.jwt.jwk-set-uri",
                () -> wireMock.baseUrl() + "/.well-known/jwks.json");
        registry.add("security.api-key", () -> TEST_API_KEY);
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @BeforeEach
    void stubJwks() {
        String jwksJson = new JWKSet(TRUSTED_KEY.toPublicJWK()).toString();
        wireMock.stubFor(WireMock.get(WireMock.urlEqualTo("/.well-known/jwks.json"))
                .willReturn(WireMock.aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody(jwksJson)));
    }

    @Test
    void productsEndpointShouldEnforceJwtAndMethodLevelRoles() throws Exception {
        String userToken = signToken(TRUSTED_KEY, "user-cat", List.of("USER"), 300);
        String adminToken = signToken(TRUSTED_KEY, "admin-cat", List.of("ADMIN"), 300);
        String noRolesToken = signToken(TRUSTED_KEY, "guest-cat", null, 300);
        String expiredToken = signToken(TRUSTED_KEY, "expired-cat", List.of("ADMIN"), -120);
        String forgedToken = signToken(UNTRUSTED_KEY, "evil-cat", List.of("ADMIN"), 300);

        String body = objectMapper.writeValueAsString(
                new ProductCreateRequest("Galaxy Boots", new BigDecimal("77.00")));
        String updatedBody = objectMapper.writeValueAsString(
                new ProductCreateRequest("Galaxy Boots Pro", new BigDecimal("88.00")));

        mockMvc.perform(get("/api/products"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/products")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + forgedToken))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/products")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + expiredToken))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/products")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + noRolesToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/products")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isForbidden());

        MvcResult created = mockMvc.perform(post("/api/products")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Galaxy Boots"))
                .andReturn();

        String id = objectMapper.readTree(created.getResponse().getContentAsString()).get("id").asText();

        mockMvc.perform(get("/api/products/" + id)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Galaxy Boots"));

        mockMvc.perform(put("/api/products/" + id)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updatedBody))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/api/products/" + id)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updatedBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Galaxy Boots Pro"));

        mockMvc.perform(delete("/api/products/" + id)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/products/" + id)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isNoContent());
    }

    @Test
    void categoriesEndpointShouldRequireValidApiKey() throws Exception {
        mockMvc.perform(get("/api/categories"))
                .andExpect(status().isUnauthorized());

        MvcResult created = mockMvc.perform(post("/api/categories")
                        .header(ApiKeyAuthenticationFilter.API_KEY_HEADER, TEST_API_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CategoryCreateRequest("Orbital Snacks"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Orbital Snacks"))
                .andReturn();

        String id = objectMapper.readTree(created.getResponse().getContentAsString()).get("id").asText();

        mockMvc.perform(delete("/api/categories/" + id)
                        .header(ApiKeyAuthenticationFilter.API_KEY_HEADER, TEST_API_KEY))
                .andExpect(status().isNoContent());
    }

    @Test
    void filterChainsShouldBeIsolatedBetweenApiKeyAndJwt() throws Exception {
        String adminToken = signToken(TRUSTED_KEY, "admin-cat", List.of("ADMIN"), 300);

        mockMvc.perform(get("/api/products")
                        .header(ApiKeyAuthenticationFilter.API_KEY_HEADER, TEST_API_KEY))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/categories")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isUnauthorized());
    }

    private String signToken(RSAKey key, String subject, List<String> roles, long expiresInSeconds) throws Exception {
        Instant now = Instant.now();
        JWTClaimsSet.Builder claimsBuilder = new JWTClaimsSet.Builder()
                .subject(subject)
                .issueTime(Date.from(now.minusSeconds(300)))
                .expirationTime(Date.from(now.plusSeconds(expiresInSeconds)));
        if (roles != null) {
            claimsBuilder.claim("roles", roles);
        }
        SignedJWT jwt = new SignedJWT(
                new JWSHeader.Builder(JWSAlgorithm.RS256).keyID(key.getKeyID()).build(),
                claimsBuilder.build());
        jwt.sign(new RSASSASigner(key));
        return jwt.serialize();
    }
}