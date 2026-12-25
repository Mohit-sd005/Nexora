package com.nexora.identity;

import java.util.Map;
import java.util.UUID;
import org.springframework.security.oauth2.jwt.Jwt;

/** Who Supabase says the caller is. Built only from a token that Spring Security has verified. */
record VerifiedIdentity(UUID supabaseUserId, String email, String displayName) {

    private static final int MAX_DISPLAY_NAME_LENGTH = 200;

    static VerifiedIdentity from(Jwt token) {
        return new VerifiedIdentity(
                UUID.fromString(token.getSubject()),
                token.getClaimAsString("email"),
                displayName(token));
    }

    boolean hasEmail() {
        return email != null && !email.isBlank();
    }

    /** People can edit this value themselves, so use it for display only, never for permissions. */
    private static String displayName(Jwt token) {
        Map<String, Object> metadata = token.getClaimAsMap("user_metadata");
        if (metadata == null || !(metadata.get("full_name") instanceof String name)) {
            return null;
        }
        String trimmed = name.strip();
        return trimmed.isEmpty() || trimmed.length() > MAX_DISPLAY_NAME_LENGTH ? null : trimmed;
    }
}
