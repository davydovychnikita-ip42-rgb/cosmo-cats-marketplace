package com.nikita.cosmocats.security;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;

import java.time.Instant;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class JwtRoleConverterTest {

    private final JwtRoleConverter converter = new JwtRoleConverter();

    @Test
    void convertShouldTrimPrefixRolesAndPreserveExistingPrefix() {
        Jwt jwt = new Jwt("token", Instant.now(), Instant.now().plusSeconds(60),
                Map.of("alg", "RS256"),
                Map.of("sub", "cosmo-cat", "roles", Arrays.asList(" ADMIN ", "ROLE_USER", "   ", null)));

        Collection<GrantedAuthority> authorities = converter.convert(jwt);

        assertThat(authorities)
                .extracting(GrantedAuthority::getAuthority)
                .containsExactly("ROLE_ADMIN", "ROLE_USER");
    }

    @Test
    void convertShouldReturnEmptyWhenRolesClaimIsMissingOrEmpty() {
        Jwt missingClaimJwt = new Jwt("token", Instant.now(), Instant.now().plusSeconds(60),
                Map.of("alg", "RS256"),
                Map.of("sub", "cosmo-cat"));
        Jwt emptyRolesJwt = new Jwt("token", Instant.now(), Instant.now().plusSeconds(60),
                Map.of("alg", "RS256"),
                Map.of("sub", "cosmo-cat", "roles", List.of()));

        assertThat(converter.convert(missingClaimJwt)).isEmpty();
        assertThat(converter.convert(emptyRolesJwt)).isEmpty();
    }
}