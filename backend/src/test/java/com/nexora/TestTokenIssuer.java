package com.nexora;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.ECDSASigner;
import com.nimbusds.jose.jwk.Curve;
import com.nimbusds.jose.jwk.ECKey;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.gen.ECKeyGenerator;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;
import java.util.function.Consumer;
import org.springframework.boot.test.util.TestPropertyValues;
import org.springframework.context.ApplicationContextInitializer;
import org.springframework.context.ApplicationListener;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.event.ContextClosedEvent;

/** Stands in for Supabase Auth: signs tokens and publishes its public key on this computer. */
public class TestTokenIssuer {

    private static final String KEY_ID = "test-key";

    private final ECKey trustedKey = newKey();
    private final ECKey untrustedKey = newKey();
    private final HttpServer server;

    private TestTokenIssuer() {
        try {
            server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
        byte[] publicKeys = new JWKSet(trustedKey.toPublicJWK()).toString().getBytes(StandardCharsets.UTF_8);
        server.createContext("/auth/v1/.well-known/jwks.json", exchange -> {
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, publicKeys.length);
            exchange.getResponseBody().write(publicKeys);
            exchange.close();
        });
        server.start();
    }

    /** An Authorization header for a valid token. */
    public String validToken(UUID supabaseUserId, String email) {
        return token(claims -> claims.subject(supabaseUserId.toString()).claim("email", email));
    }

    /** An Authorization header for a correctly signed token with some claims changed. */
    public String token(Consumer<JWTClaimsSet.Builder> changes) {
        return sign(trustedKey, changes);
    }

    /** An Authorization header for a token signed with a key that Nexora does not trust. */
    public String forgedToken() {
        return sign(untrustedKey, claims -> { });
    }

    private String sign(ECKey key, Consumer<JWTClaimsSet.Builder> changes) {
        JWTClaimsSet.Builder claims = new JWTClaimsSet.Builder()
                .issuer(issuer())
                .audience("authenticated")
                .subject(UUID.randomUUID().toString())
                .claim("email", "person@example.com")
                .expirationTime(Date.from(Instant.now().plusSeconds(600)));
        changes.accept(claims);
        SignedJWT token = new SignedJWT(
                new JWSHeader.Builder(JWSAlgorithm.ES256).keyID(KEY_ID).build(), claims.build());
        try {
            token.sign(new ECDSASigner(key));
        } catch (JOSEException exception) {
            throw new IllegalStateException(exception);
        }
        return "Bearer " + token.serialize();
    }

    private String issuer() {
        return "http://localhost:" + server.getAddress().getPort() + "/auth/v1";
    }

    private static ECKey newKey() {
        try {
            return new ECKeyGenerator(Curve.P_256).keyID(KEY_ID).generate();
        } catch (JOSEException exception) {
            throw new IllegalStateException(exception);
        }
    }

    /** Starts the issuer before the application, and stops it when the application closes. */
    static class Initializer implements ApplicationContextInitializer<ConfigurableApplicationContext> {

        @Override
        public void initialize(ConfigurableApplicationContext context) {
            TestTokenIssuer issuer = new TestTokenIssuer();
            TestPropertyValues.of("nexora.auth.issuer=" + issuer.issuer()).applyTo(context);
            context.getBeanFactory().registerSingleton("testTokenIssuer", issuer);
            context.addApplicationListener(
                    (ApplicationListener<ContextClosedEvent>) event -> issuer.server.stop(0));
        }
    }
}
