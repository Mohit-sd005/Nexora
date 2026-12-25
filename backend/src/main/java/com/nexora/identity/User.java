package com.nexora.identity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** A person known to Nexora. New rows are created by {@link UserRepository#insertIfAbsent}. */
@Entity
@Table(name = "users", schema = "nexora")
class User {

    @Id
    private UUID id;

    @Column(name = "supabase_user_id", nullable = false, updatable = false)
    private UUID supabaseUserId;

    @Column(nullable = false)
    private String email;

    @Column(name = "display_name")
    private String displayName;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected User() {
        // Required by JPA.
    }

    UUID getId() {
        return id;
    }

    String getEmail() {
        return email;
    }

    String getDisplayName() {
        return displayName;
    }

    void changeEmail(String newEmail) {
        this.email = newEmail;
    }
}
