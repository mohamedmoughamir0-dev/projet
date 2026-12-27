package com.example.statementservice.security;

import org.springframework.security.oauth2.jwt.Jwt;

/** Lecture de l'identité du client dans le token Keycloak. */
public final class JwtClaims {
    private JwtClaims() {
    }

    /** Attribut utilisateur Keycloak "customerId", ajouté au token par un mapper. */
    public static Long customerId(Jwt jwt) {
        Object value = jwt.getClaims().get("customerId");
        if (value instanceof Number n) return n.longValue();
        if (value instanceof String s && !s.isBlank()) {
            try {
                return Long.parseLong(s.trim());
            } catch (NumberFormatException e) {
                return null;
            }
        }
        return null;
    }

    public static String username(Jwt jwt) {
        String username = jwt.getClaimAsString("preferred_username");
        return username != null ? username : jwt.getSubject();
    }

    public static boolean hasRole(Jwt jwt, String role) {
        return new KeycloakRealmRoleConverter().convert(jwt).stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_" + role));
    }
}
