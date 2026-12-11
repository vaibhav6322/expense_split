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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthenticationServiceTest {

    @Mock
    private UserAccountRepository userAccountRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtTokenService jwtTokenService;

    private AuthenticationService authenticationService;

    @BeforeEach
    void setUp() {
        authenticationService = new AuthenticationService(
                userAccountRepository,
                passwordEncoder,
                jwtTokenService
        );
    }

    @Test
    void registerNormalizesEmailAndStoresOnlyEncodedPassword() {
        RegisterRequest request = new RegisterRequest(
                "  Alice@Example.com ",
                "a-strong-password",
                " Alice "
        );
        AuthResponse response = new AuthResponse(
                "Bearer",
                "token",
                null,
                null
        );
        when(userAccountRepository.existsByEmailIgnoreCase("alice@example.com")).thenReturn(false);
        when(passwordEncoder.encode("a-strong-password")).thenReturn("encoded-password");
        when(userAccountRepository.saveAndFlush(any(UserAccount.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(jwtTokenService.issueFor(any(UserAccount.class))).thenReturn(response);

        AuthResponse result = authenticationService.register(request);

        ArgumentCaptor<UserAccount> userCaptor = ArgumentCaptor.forClass(UserAccount.class);
        verify(userAccountRepository).saveAndFlush(userCaptor.capture());
        assertEquals("alice@example.com", userCaptor.getValue().getEmail());
        assertEquals("encoded-password", userCaptor.getValue().getPasswordHash());
        assertEquals("Alice", userCaptor.getValue().getDisplayName());
        assertEquals(response, result);
    }

    @Test
    void registerRejectsDuplicateEmail() {
        when(userAccountRepository.existsByEmailIgnoreCase("alice@example.com")).thenReturn(true);

        assertThrows(
                EmailAlreadyRegisteredException.class,
                () -> authenticationService.register(
                        new RegisterRequest("alice@example.com", "a-strong-password", "Alice")
                )
        );
    }

    @Test
    void registerRejectsPasswordsOverTheBcryptByteLimit() {
        String password = "\u00e9".repeat(37);

        assertThrows(
                PasswordTooLongException.class,
                () -> authenticationService.register(
                        new RegisterRequest("alice@example.com", password, "Alice")
                )
        );
    }

    @Test
    void authenticateReturnsTheSameGenericErrorForUnknownUsers() {
        when(userAccountRepository.findByEmailIgnoreCase("alice@example.com")).thenReturn(Optional.empty());

        assertThrows(
                InvalidCredentialsException.class,
                () -> authenticationService.authenticate(
                        new LoginRequest("Alice@Example.com", "wrong-password")
                )
        );
    }

    @Test
    void authenticateIssuesTokenAfterPasswordMatches() {
        UserAccount user = new UserAccount(
                UUID.randomUUID(),
                "alice@example.com",
                "encoded-password",
                "Alice"
        );
        AuthResponse response = new AuthResponse("Bearer", "token", null, null);
        when(userAccountRepository.findByEmailIgnoreCase("alice@example.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("a-strong-password", "encoded-password")).thenReturn(true);
        when(jwtTokenService.issueFor(user)).thenReturn(response);

        AuthResponse result = authenticationService.authenticate(
                new LoginRequest("Alice@Example.com", "a-strong-password")
        );

        assertEquals(response, result);
    }
}
