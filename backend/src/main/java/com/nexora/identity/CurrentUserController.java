package com.nexora.identity;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/** The caller is always taken from the verified token, never from the request body or address. */
@RestController
@RequestMapping("/api/me")
class CurrentUserController {

    private final UserService userService;

    CurrentUserController(UserService userService) {
        this.userService = userService;
    }

    /** Read-only. Returns 404 until the caller has registered. */
    @GetMapping
    UserProfile get(@AuthenticationPrincipal Jwt token) {
        return userService.find(VerifiedIdentity.from(token).supabaseUserId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "This account is not registered in Nexora yet"));
    }

    /** Registers the caller. Returns 201 the first time and 200 after that. */
    @PostMapping
    ResponseEntity<UserProfile> register(@AuthenticationPrincipal Jwt token) {
        VerifiedIdentity identity = VerifiedIdentity.from(token);
        if (!identity.hasEmail()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Nexora accounts need an email address");
        }
        UserService.Registration registration = userService.register(identity);
        HttpStatus status = registration.created() ? HttpStatus.CREATED : HttpStatus.OK;
        return ResponseEntity.status(status).body(registration.profile());
    }
}
