package lk.serendib.foodservice.security;

import io.jsonwebtoken.Claims;
import lk.serendib.foodservice.domain.Role;
import lk.serendib.foodservice.domain.UserAccount;
import lk.serendib.foodservice.domain.Warehouse;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtServiceUnitTest {

    private static final String TEST_SECRET = "unit-test-secret-key-at-least-32-bytes-long-2026";

    @Test
    void shouldGenerateAndParseValidTokenWithClaims() {
        Clock fixedClock = Clock.fixed(Instant.parse("2026-12-18T05:00:00Z"), ZoneOffset.UTC);
        JwtService jwtService = new JwtService(new JwtProperties(TEST_SECRET, 60), fixedClock);

        Warehouse hub = new Warehouse("CMB-01", "Peliyagoda Cold Hub", "Colombo",
                "Western Province", "Peliyagoda", true);
        UserAccount staff = new UserAccount("colombo.staff@serendib.lk", "hash",
                "Kasun Jayawardena", Role.WAREHOUSE_STAFF, null, null, hub);
        UserPrincipal principal = UserPrincipal.from(staff);

        String token = jwtService.generateToken(principal);
        Optional<Claims> claimsOpt = jwtService.parseValidClaims(token);

        assertThat(claimsOpt).isPresent();
        assertThat(claimsOpt.get().getSubject()).isEqualTo("colombo.staff@serendib.lk");
        assertThat(claimsOpt.get().get("role", String.class)).isEqualTo("WAREHOUSE_STAFF");
    }

    @Test
    void shouldRejectExpiredToken() {
        Instant issuedAt = Instant.parse("2026-12-18T05:00:00Z");
        JwtService issuer = new JwtService(new JwtProperties(TEST_SECRET, 15), Clock.fixed(issuedAt, ZoneOffset.UTC));
        JwtService verifierAfterExpiry = new JwtService(
                new JwtProperties(TEST_SECRET, 15),
                Clock.fixed(issuedAt.plusSeconds(16 * 60), ZoneOffset.UTC)
        );

        UserAccount restaurant = new UserAccount("chef@gallefacekitchen.lk", "hash",
                "Anushka", Role.RESTAURANT, "Galle Face Kitchen", "Colombo", null);
        String token = issuer.generateToken(UserPrincipal.from(restaurant));

        assertThat(verifierAfterExpiry.parseValidClaims(token)).isEmpty();
    }

    @Test
    void shouldRejectTamperedToken() {
        Clock fixedClock = Clock.fixed(Instant.parse("2026-12-18T05:00:00Z"), ZoneOffset.UTC);
        JwtService jwtService = new JwtService(new JwtProperties(TEST_SECRET, 60), fixedClock);

        UserAccount admin = new UserAccount("admin@serendib.lk", "hash",
                "Nimal", Role.ADMIN, null, null, null);
        String token = jwtService.generateToken(UserPrincipal.from(admin));
        String tampered = token.substring(0, token.length() - 4) + "XXXX";

        assertThat(jwtService.parseValidClaims(tampered)).isEmpty();
    }

    @Test
    void shouldRejectShortSigningSecret() {
        assertThatThrownBy(() -> new JwtService(new JwtProperties("too-short", 60), Clock.systemUTC()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("32 bytes");
    }
}
