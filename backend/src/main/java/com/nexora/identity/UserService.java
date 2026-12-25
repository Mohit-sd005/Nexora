package com.nexora.identity;

import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class UserService {

    private final UserRepository users;

    UserService(UserRepository users) {
        this.users = users;
    }

    @Transactional(readOnly = true)
    Optional<UserProfile> find(UUID supabaseUserId) {
        return users.findBySupabaseUserId(supabaseUserId).map(UserProfile::of);
    }

    /** Safe to repeat: later calls return the same user and pick up a changed email address. */
    @Transactional
    Registration register(VerifiedIdentity identity) {
        boolean created = users.insertIfAbsent(
                identity.supabaseUserId(), identity.email(), identity.displayName()) == 1;
        User user = users.findBySupabaseUserId(identity.supabaseUserId()).orElseThrow();
        if (!user.getEmail().equals(identity.email())) {
            user.changeEmail(identity.email());
        }
        return new Registration(UserProfile.of(user), created);
    }

    record Registration(UserProfile profile, boolean created) {
    }
}
