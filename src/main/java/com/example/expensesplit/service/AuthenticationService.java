package com.example.expensesplit.service;

import com.example.expensesplit.dto.request.LoginRequest;
import com.example.expensesplit.dto.request.RegisterRequest;
import com.example.expensesplit.dto.response.AuthResponse;
import com.example.expensesplit.entity.UserAccount;
import com.example.expensesplit.exception.EmailAlreadyRegisteredException;
import com.example.expensesplit.exception.InvalidCredentialsException;
import com.example.expensesplit.exception.PasswordTooLongException;
import com.example.expensesplit.repository.UserAccountRepository;
import com.example.expensesplit.security.JwtTokenService;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.UUID;

@Service
public class AuthenticationService {

    private static final String EMAIL_UNIQUE_CONSTRAINT = "uq_user_accounts_email_lower";
    private static final int BCRYPT_MAX_PASSWORD_BYTES = 72;

    private final UserAccountRepository userAccountRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenService jwtTokenService;

    public AuthenticationService(
            UserAccountRepository userAccountRepository,
            PasswordEncoder passwordEncoder,
            JwtTokenService jwtTokenService
    ) {
        this.userAccountRepository = userAccountRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenService = jwtTokenService;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String email = normalizeEmail(request.email());
        ensurePasswordWithinBcryptLimit(request.password());
        if (userAccountRepository.existsByEmailIgnoreCase(email)) {
            throw new EmailAlreadyRegisteredException();
        }

        UserAccount user = new UserAccount(
                UUID.randomUUID(),
                email,
                passwordEncoder.encode(request.password()),
                request.displayName().trim()
        );

        try {
            userAccountRepository.saveAndFlush(user);
        } catch (DataIntegrityViolationException exception) {
            if (isEmailUniqueConstraintViolation(exception)) {
                throw new EmailAlreadyRegisteredException();
            }
            throw exception;
        }

        return jwtTokenService.issueFor(user);
    }

    @Transactional(readOnly = true)
    public AuthResponse authenticate(LoginRequest request) {
        String email = normalizeEmail(request.email());
        if (isPasswordTooLong(request.password())) {
            throw new InvalidCredentialsException();
        }

        UserAccount user = userAccountRepository.findByEmailIgnoreCase(email)
                .orElseThrow(InvalidCredentialsException::new);
        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new InvalidCredentialsException();
        }

        return jwtTokenService.issueFor(user);
    }

    private static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private static void ensurePasswordWithinBcryptLimit(String password) {
        if (isPasswordTooLong(password)) {
            throw new PasswordTooLongException();
        }
    }

    private static boolean isPasswordTooLong(String password) {
        return password.getBytes(StandardCharsets.UTF_8).length > BCRYPT_MAX_PASSWORD_BYTES;
    }

    private static boolean isEmailUniqueConstraintViolation(Throwable failure) {
        Throwable cause = failure;
        while (cause != null) {
            if (cause instanceof ConstraintViolationException violation
                    && EMAIL_UNIQUE_CONSTRAINT.equals(violation.getConstraintName())) {
                return true;
            }
            cause = cause.getCause();
        }
        return false;
    }
}
