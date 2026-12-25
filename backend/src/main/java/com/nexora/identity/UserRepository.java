package com.nexora.identity;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

interface UserRepository extends Repository<User, UUID> {

    Optional<User> findBySupabaseUserId(UUID supabaseUserId);

    /**
     * Creates the user unless it already exists. The database decides, so two first requests at the
     * same moment still create one user.
     *
     * @return 1 if the user was created, 0 if it already existed
     */
    @Modifying
    @Query(nativeQuery = true, value = """
            insert into nexora.users (supabase_user_id, email, display_name)
            values (:supabaseUserId, :email, cast(:displayName as text))
            on conflict (supabase_user_id) do nothing
            """)
    int insertIfAbsent(UUID supabaseUserId, String email, String displayName);
}
