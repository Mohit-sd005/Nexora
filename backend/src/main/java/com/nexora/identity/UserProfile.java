package com.nexora.identity;

import java.util.UUID;

record UserProfile(UUID id, String email, String displayName) {

    static UserProfile of(User user) {
        return new UserProfile(user.getId(), user.getEmail(), user.getDisplayName());
    }
}
