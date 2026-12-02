package com.nebras.auth;

import com.nebras.auth.AuthDtos.*;
import com.nebras.security.JwtService;
import com.nebras.user.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AuthService {
    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final JwtService jwt;
    private final LoginAttemptService attempts;

    public AuthService(UserRepository users, PasswordEncoder encoder, JwtService jwt, LoginAttemptService attempts) {
        this.users = users; this.encoder = encoder; this.jwt = jwt; this.attempts = attempts;
    }

    public LoginResponse login(LoginRequest r, String clientAddress) {
        String key = LoginAttemptService.key(r.email(), clientAddress);
        if (attempts.isBlocked(key))
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "محاولات كثيرة. حاول بعد 15 دقيقة.");

        var u = users.findByEmailIgnoreCaseAndActiveTrue(r.email().trim()).orElse(null);
        if (u == null || !encoder.matches(r.password(), u.getPasswordHash())) {
            attempts.recordFailure(key);
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "بيانات الدخول غير صحيحة");
        }
        attempts.recordSuccess(key);
        String role = u.getRole().name();
        return new LoginResponse(jwt.create(u.getId(), role), role, u.getFullName());
    }
}
