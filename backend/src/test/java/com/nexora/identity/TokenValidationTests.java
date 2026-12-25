package com.nexora.identity;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.nexora.DatabaseIntegrationTest;
import com.nexora.TestTokenIssuer;
import java.time.Instant;
import java.util.Date;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.MockMvc;

@DatabaseIntegrationTest
@AutoConfigureMockMvc
class TokenValidationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TestTokenIssuer tokens;

    @Test
    void acceptsAValidToken() throws Exception {
        mockMvc.perform(post("/api/me").header(HttpHeaders.AUTHORIZATION, tokens.token(claims -> { })))
                .andExpect(status().isCreated());
    }

    @Test
    void rejectsAMissingToken() throws Exception {
        mockMvc.perform(get("/api/me")).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/me")).andExpect(status().isUnauthorized());
    }

    @Test
    void rejectsAForgedSignature() throws Exception {
        expectRejected(tokens.forgedToken());
    }

    @Test
    void rejectsAnExpiredToken() throws Exception {
        expectRejected(tokens.token(claims ->
                claims.expirationTime(Date.from(Instant.now().minusSeconds(600)))));
    }

    @Test
    void rejectsAnotherIssuer() throws Exception {
        expectRejected(tokens.token(claims -> claims.issuer("https://example.com/auth/v1")));
    }

    @Test
    void rejectsAnotherAudience() throws Exception {
        expectRejected(tokens.token(claims -> claims.audience("another-app")));
    }

    @Test
    void rejectsASubjectThatIsNotAUserId() throws Exception {
        expectRejected(tokens.token(claims -> claims.subject("not-a-uuid")));
    }

    private void expectRejected(String authorization) throws Exception {
        mockMvc.perform(post("/api/me").header(HttpHeaders.AUTHORIZATION, authorization))
                .andExpect(status().isUnauthorized());
    }
}
