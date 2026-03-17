package io.micromcp.security;

import java.util.*;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

public class JwtAuthenticator implements Authenticator {
    private final String secret;

    public JwtAuthenticator(String secret) { this.secret = secret; }

    @Override
    public SecurityContext authenticate(Map<String, String> headers) throws AuthenticationException {
        String auth = headers.get("Authorization");
        if (auth == null) auth = headers.get("authorization");
        if (auth == null || !auth.startsWith("Bearer ")) {
            throw new AuthenticationException("Missing or invalid Authorization header");
        }
        String token = auth.substring(7);
        String[] parts = token.split("\\.");
        if (parts.length != 3) throw new AuthenticationException("Invalid JWT format");

        try {
            String payloadJson = new String(Base64.getUrlDecoder().decode(parts[1]), StandardCharsets.UTF_8);
            Map<String, Object> claims = parseJson(payloadJson);

            // Check expiry
            Object exp = claims.get("exp");
            if (exp != null) {
                long expTime = ((Number) exp).longValue() * 1000L;
                if (System.currentTimeMillis() > expTime) {
                    throw new AuthenticationException("JWT token expired");
                }
            }

            String subject = claims.containsKey("sub") ? claims.get("sub").toString() : "unknown";
            List<String> roles = new ArrayList<>();
            Object rolesObj = claims.get("roles");
            if (rolesObj instanceof List) {
                for (Object r : (List<?>) rolesObj) roles.add(r.toString());
            }
            Map<String, String> strClaims = new HashMap<>();
            for (Map.Entry<String, Object> e : claims.entrySet()) {
                strClaims.put(e.getKey(), e.getValue().toString());
            }
            return new SecurityContext(subject, roles, strClaims);
        } catch (AuthenticationException e) {
            throw e;
        } catch (Exception e) {
            throw new AuthenticationException("Failed to parse JWT: " + e.getMessage(), e);
        }
    }

    // Minimal JSON parser for flat objects
    private Map<String, Object> parseJson(String json) {
        Map<String, Object> map = new HashMap<>();
        json = json.trim();
        if (json.startsWith("{")) json = json.substring(1);
        if (json.endsWith("}")) json = json.substring(0, json.length() - 1);
        for (String pair : json.split(",(?=(?:[^\"]*\"[^\"]*\")*[^\"]*$)")) {
            String[] kv = pair.split(":", 2);
            if (kv.length != 2) continue;
            String k = kv[0].trim().replaceAll("\"", "");
            String v = kv[1].trim().replaceAll("\"", "");
            try { map.put(k, Long.parseLong(v)); } catch (NumberFormatException e) { map.put(k, v); }
        }
        return map;
    }

    @Override
    public String getType() { return "jwt"; }
}
