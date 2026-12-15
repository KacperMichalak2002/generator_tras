package com.wsyska.kmichalak.routegenerator.services.impl;

import com.wsyska.kmichalak.routegenerator.dto.AuthResponse;
import com.wsyska.kmichalak.routegenerator.dto.LoginRequest;
import com.wsyska.kmichalak.routegenerator.dto.RegisterRequest;
import com.wsyska.kmichalak.routegenerator.dto.UserDto;
import com.wsyska.kmichalak.routegenerator.entities.User;
import com.wsyska.kmichalak.routegenerator.exceptions.ApiException;
import com.wsyska.kmichalak.routegenerator.repositories.UserRepository;
import com.wsyska.kmichalak.routegenerator.services.AuthService;
import com.wsyska.kmichalak.routegenerator.services.TokenService;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Optional;

@Service
public class AuthServiceImpl implements AuthService {

    private static final int MAX_PASSWORD_BYTES = 72;

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokenService;
    private final String dummyHash;

    public AuthServiceImpl(UserRepository users, PasswordEncoder passwordEncoder, TokenService tokenService) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.tokenService = tokenService;
        this.dummyHash = passwordEncoder.encode("dummy-password-for-timing");
    }

    @Override
    @Transactional
    public AuthResponse register(RegisterRequest request) {
        requirePasswordFitsBcrypt(request.password());
        String email = normalizeEmail(request.email());
        if (users.existsByEmail(email)) {
            throw emailTaken();
        }
        User user = new User(email, request.name().trim(), passwordEncoder.encode(request.password()));
        try {
            user = users.saveAndFlush(user);
        } catch (DataIntegrityViolationException e) {
            throw emailTaken();
        }
        return response(user);
    }

    @Override
    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        Optional<User> user = users.findByEmail(normalizeEmail(request.email()));
        String hash = user.map(User::getPasswordHash).orElse(dummyHash);
        boolean matches = passwordEncoder.matches(request.password(), hash);
        if (user.isEmpty() || !matches) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "Nieprawidłowy e-mail lub hasło");
        }
        return response(user.get());
    }

    private AuthResponse response(User user) {
        return new AuthResponse(tokenService.issue(user), UserDto.from(user));
    }

    private static void requirePasswordFitsBcrypt(String password) {
        if (password.getBytes(StandardCharsets.UTF_8).length > MAX_PASSWORD_BYTES) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION",
                    "Hasło jest za długie: może mieć najwyżej " + MAX_PASSWORD_BYTES
                            + " bajty, a polskie litery zajmują po 2 bajty");
        }
    }

    private static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private static ApiException emailTaken() {
        return new ApiException(HttpStatus.CONFLICT, "EMAIL_TAKEN", "Konto z tym adresem e-mail już istnieje");
    }
}
