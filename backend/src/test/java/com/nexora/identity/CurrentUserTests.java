package com.nexora.identity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.nexora.DatabaseIntegrationTest;
import com.nexora.TestTokenIssuer;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@DatabaseIntegrationTest
@AutoConfigureMockMvc
class CurrentUserTests {

    private final UUID supabaseUserId = UUID.randomUUID();

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TestTokenIssuer tokens;

    @Autowired
    private JdbcClient jdbcClient;

    @Autowired
    private UserService userService;

    @Test
    void readingTheProfileNeverCreatesAUser() throws Exception {
        mockMvc.perform(get("/api/me").header(HttpHeaders.AUTHORIZATION, tokenFor("asha@example.com")))
                .andExpect(status().isNotFound());

        assertThat(countUsers()).isZero();
    }

    @Test
    void registersOnceAndThenReturnsTheSameUser() throws Exception {
        String token = tokens.token(claims -> claims
                .subject(supabaseUserId.toString())
                .claim("email", "asha@example.com")
                .claim("user_metadata", Map.of("full_name", "Asha Rao")));

        mockMvc.perform(post("/api/me").header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("asha@example.com"))
                .andExpect(jsonPath("$.displayName").value("Asha Rao"));
        mockMvc.perform(post("/api/me").header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/me").header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("asha@example.com"));

        assertThat(countUsers()).isOne();
    }

    @Test
    void picksUpAChangedEmailAddress() throws Exception {
        mockMvc.perform(post("/api/me").header(HttpHeaders.AUTHORIZATION, tokenFor("old@example.com")))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/me").header(HttpHeaders.AUTHORIZATION, tokenFor("new@example.com")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("new@example.com"));
    }

    @Test
    void ignoresAnIdentitySentInTheRequestBody() throws Exception {
        mockMvc.perform(post("/api/me")
                        .header(HttpHeaders.AUTHORIZATION, tokenFor("asha@example.com"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email": "boss@example.com", "role": "SUPER_ADMIN"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("asha@example.com"));
    }

    @Test
    void refusesAnAccountWithoutAnEmailAddress() throws Exception {
        mockMvc.perform(post("/api/me").header(HttpHeaders.AUTHORIZATION, tokenFor("")))
                .andExpect(status().isForbidden());

        assertThat(countUsers()).isZero();
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void createsOneUserWhenFirstRequestsArriveTogether() throws Exception {
        VerifiedIdentity identity = new VerifiedIdentity(supabaseUserId, "asha@example.com", null);
        Callable<UserService.Registration> register = () -> userService.register(identity);

        try (ExecutorService executor = Executors.newFixedThreadPool(4)) {
            int created = 0;
            for (Future<UserService.Registration> result
                    : executor.invokeAll(List.of(register, register, register, register))) {
                created += result.get().created() ? 1 : 0;
            }
            assertThat(created).isOne();
            assertThat(countUsers()).isOne();
        } finally {
            // This test commits its data, so it has to clean up after itself.
            jdbcClient.sql("delete from nexora.users where supabase_user_id = :id")
                    .param("id", supabaseUserId)
                    .update();
        }
    }

    private String tokenFor(String email) {
        return tokens.validToken(supabaseUserId, email);
    }

    private int countUsers() {
        return jdbcClient.sql("select count(*) from nexora.users where supabase_user_id = :id")
                .param("id", supabaseUserId)
                .query(Integer.class)
                .single();
    }
}
