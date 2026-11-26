package fm.echo.server.security;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

class JwtUtilTest {

    private final JwtUtil jwt = new JwtUtil("test-secret-key-for-unit-test", 1);

    @Test
    void shouldRoundTripClaims() {
        String token = jwt.issue(7L, "admin", "内容管理员", "SUPER_ADMIN");
        AuthContext.Current current = jwt.verify(token);
        assertNotNull(current);
        assertEquals(7L, current.id());
        assertEquals("admin", current.username());
        assertEquals("内容管理员", current.name());
        assertEquals("SUPER_ADMIN", current.role());
    }

    @Test
    void shouldRejectTamperedSignature() {
        String token = jwt.issue(1L, "a", "b", "AUDITOR");
        String tampered = token.substring(0, token.length() - 2) + "xx";
        assertNull(jwt.verify(tampered));
    }

    @Test
    void shouldRejectGarbage() {
        assertNull(jwt.verify(null));
        assertNull(jwt.verify(""));
        assertNull(jwt.verify("no-dot-here"));
        assertNull(jwt.verify("a.b.c"));
    }
}
