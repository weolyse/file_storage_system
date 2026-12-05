package dev.a2.file_storage_system.service;

import dev.a2.file_storage_system.dto.*;
import dev.a2.file_storage_system.model.entity.User;
import dev.a2.file_storage_system.model.exceptions.DuplicateEmailException;
import dev.a2.file_storage_system.model.exceptions.InvalidPasswordException;
import dev.a2.file_storage_system.repository.UserRepository;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Service;

@Service
public class AuthService {
    private static final Duration TOKEN_LIFETIME = Duration.ofMinutes(15);
    private final UserRepository users;
    private final PasswordEncoder passwords;
    private final AuthenticationManager authentication;
    private final JwtEncoder tokens;
    private final String issuer;
    private final String audience;

    public AuthService(UserRepository users, PasswordEncoder passwords, AuthenticationManager authentication,
                       JwtEncoder tokens, @Value("${app.jwt.issuer}") String issuer,
                       @Value("${app.jwt.audience}") String audience) {
        this.users = users;
        this.passwords = passwords;
        this.authentication = authentication;
        this.tokens = tokens;
        this.issuer = issuer;
        this.audience = audience;
    }

    public UserResponse register(RegisterRequest request) {
        if (!fitsBcrypt(request.getPassword())) throw new InvalidPasswordException();
        if (users.existsByEmail(request.getEmail())) throw new DuplicateEmailException();

        var user = new User();
        user.setEmail(request.getEmail());
        user.setName(request.getName());
        user.setRole("USER");
        user.setPasswordHash(passwords.encode(request.getPassword()));
        try {
            return response(users.saveAndFlush(user));
        } catch (DataIntegrityViolationException exception) {
            for (Throwable cause = exception; cause != null; cause = cause.getCause()) {
                if (cause instanceof ConstraintViolationException violation
                        && "users_email_key".equals(violation.getConstraintName())) {
                    throw new DuplicateEmailException();
                }
            }
            throw exception;
        }
    }

    public TokenResponse login(LoginRequest request) {
        if (!fitsBcrypt(request.getPassword())) throw new BadCredentialsException("Invalid credentials");
        var principal = authentication.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated(request.getEmail(), request.getPassword()));
        var now = Instant.now();
        var claims = JwtClaimsSet.builder().subject(principal.getName()).issuer(issuer)
                .audience(List.of(audience)).issuedAt(now).expiresAt(now.plus(TOKEN_LIFETIME)).build();
        var jwt = tokens.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims));
        return new TokenResponse(jwt.getTokenValue(), "Bearer", TOKEN_LIFETIME.toSeconds());
    }

    public UserResponse me(UUID id) {
        return users.findById(id).map(AuthService::response)
                .orElseThrow(() -> new BadCredentialsException("Account unavailable"));
    }

    private static boolean fitsBcrypt(String password) {
        return password.getBytes(StandardCharsets.UTF_8).length <= 72;
    }

    private static UserResponse response(User user) {
        return new UserResponse(user.getId(), user.getEmail(), user.getName(), user.getRole(), user.getCreatedAt());
    }
}
