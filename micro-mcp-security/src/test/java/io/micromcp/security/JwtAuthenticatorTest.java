package io.micromcp.security;

import org.junit.Test;
import java.util.*;
import java.nio.charset.StandardCharsets;
import static org.junit.Assert.*;

public class JwtAuthenticatorTest {

    // Build a minimal JWT: header.payload.signature (signature not verified in impl)
    private String buildToken(Map<String, Object> claims) {
        String header = base64("{\"alg\":\"HS256\",\"typ\":\"JWT\"}");
        StringBuilder sb = new StringBuilder("{");
        boolean first = true;
        for (Map.Entry<String, Object> e : claims.entrySet()) {
            if (!first) sb.append(",");
            sb.append("\"").append(e.getKey()).append("\":");
            if (e.getValue() instanceof String) sb.append("\"").append(e.getValue()).append("\"");
            else sb.append(e.getValue());
            first = false;
        }
        sb.append("}");
        String payload = base64(sb.toString());
        return header + "." + payload + ".sig";
    }

    private String base64(String s) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(s.getBytes(StandardCharsets.UTF_8));
    }

    @Test
    public void testValidTokenAuthenticated() throws Exception {
        Map<String, Object> claims = new LinkedHashMap<>();
        claims.put("sub", "alice");
        claims.put("exp", (System.currentTimeMillis() / 1000) + 3600);
        JwtAuthenticator auth = new JwtAuthenticator("secret");
        SecurityContext ctx = auth.authenticate(Collections.singletonMap("Authorization", "Bearer " + buildToken(claims)));
        assertEquals("alice", ctx.getPrincipal());
    }

    @Test(expected = AuthenticationException.class)
    public void testExpiredTokenThrows() throws Exception {
        Map<String, Object> claims = new LinkedHashMap<>();
        claims.put("sub", "alice");
        claims.put("exp", (System.currentTimeMillis() / 1000) - 10);
        JwtAuthenticator auth = new JwtAuthenticator("secret");
        auth.authenticate(Collections.singletonMap("Authorization", "Bearer " + buildToken(claims)));
    }

    @Test(expected = AuthenticationException.class)
    public void testMissingAuthHeaderThrows() throws Exception {
        new JwtAuthenticator("secret").authenticate(Collections.emptyMap());
    }

    @Test(expected = AuthenticationException.class)
    public void testInvalidFormatThrows() throws Exception {
        new JwtAuthenticator("secret").authenticate(Collections.singletonMap("Authorization", "Bearer notajwt"));
    }

    @Test
    public void testGetType() {
        assertEquals("jwt", new JwtAuthenticator("secret").getType());
    }
}
