package com.worksphere.workflow.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.worksphere.workflow.domain.entity.User;
import com.worksphere.workflow.domain.enums.Role;
import io.jsonwebtoken.JwtException;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class JwtServiceTest {

    private static final String TEST_SECRET =
        "d29ya3NwaGVyZS10ZXN0LWp3dC1zZWNyZXQta2V5LW11c3QtYmUtYXQtbGVhc3QtMzItYnl0ZXM=";

    @Test
    void generateAndParseTokenPreservesTenantAndRoleClaims() {
        JwtService jwtService = new JwtService(TEST_SECRET, 3600_000L);
        UUID userId = UUID.randomUUID();
        UUID orgId = UUID.randomUUID();
        User user = new User(orgId, "Alice Manager", "alice@acme.com", "hash", Role.MANAGER, "Engineering");
        user.setId(userId);

        String token = jwtService.generateToken(user);
        AuthenticatedUser parsed = jwtService.parseToken(token);

        assertThat(parsed.getUserId()).isEqualTo(userId);
        assertThat(parsed.getOrganizationId()).isEqualTo(orgId);
        assertThat(parsed.getEmail()).isEqualTo("alice@acme.com");
        assertThat(parsed.getRole()).isEqualTo(Role.MANAGER);
        assertThat(parsed.getAuthorities()).extracting("authority").containsExactly("ROLE_MANAGER");
    }

    @Test
    void parseTokenRejectsTamperedOrExpiredTokens() {
        JwtService validService = new JwtService(TEST_SECRET, 3600_000L);
        User user = new User(UUID.randomUUID(), "Bob", "bob@acme.com", "hash", Role.EMPLOYEE, "HR");
        user.setId(UUID.randomUUID());

        String tampered = validService.generateToken(user) + "tampered";
        assertThatThrownBy(() -> validService.parseToken(tampered))
            .isInstanceOf(JwtException.class);

        JwtService expiredService = new JwtService(TEST_SECRET, -1000L);
        String expired = expiredService.generateToken(user);
        assertThatThrownBy(() -> validService.parseToken(expired))
            .isInstanceOf(JwtException.class);
    }
}
