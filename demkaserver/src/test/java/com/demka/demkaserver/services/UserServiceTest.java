package com.demka.demkaserver.services;

import com.demka.demkaserver.dto.RegisterRequest;
import com.demka.demkaserver.entities.User;
import com.demka.demkaserver.errors.ApiException;
import com.demka.demkaserver.repos.UserRepository;
import com.demka.demkaserver.security.AuthSession;
import com.demka.demkaserver.security.PasswordService;
import com.demka.demkaserver.security.SessionTokens;
import com.demka.demkaserver.security.TokenService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordService passwordService;

    @Mock
    private TokenService tokenService;

    @InjectMocks
    private UserService userService;

    @Test
    void registerCreatesUserWithNormalizedLoginAndHashedSecrets() {
        when(userRepository.existsByLogin("test@example.com")).thenReturn(false);
        when(userRepository.existsByName("Alice")).thenReturn(false);
        when(passwordService.encode("password123")).thenReturn("bcrypt-password");
        when(passwordService.encode("master-key-123")).thenReturn("bcrypt-master");
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        User user = userService.register(new RegisterRequest(
                "  Test@Example.com ",
                "password123",
                " Alice ",
                "master-key-123"
        ));

        assertThat(user.getLogin()).isEqualTo("test@example.com");
        assertThat(user.getName()).isEqualTo("Alice");
        assertThat(user.getPassword()).isEqualTo("bcrypt-password");
        assertThat(user.getMasterKey()).isEqualTo("bcrypt-master");
        assertThat(user.getKey()).isNotBlank();
        assertThat(user.getId()).isNotBlank();
        assertThat(user.getTimeCreated()).isPositive();
    }

    @Test
    void registerRejectsSamePasswordAndMasterKey() {
        assertThatThrownBy(() -> userService.register(new RegisterRequest(
                "test@example.com",
                "password123",
                "Alice",
                "password123"
        )))
                .isInstanceOf(ApiException.class)
                .extracting(exception -> ((ApiException) exception).getCode())
                .isEqualTo("SAME_SECRETS");

        verify(userRepository, never()).save(any());
    }

    @Test
    void registerRejectsDuplicateLogin() {
        when(userRepository.existsByLogin("test@example.com")).thenReturn(true);

        assertThatThrownBy(() -> userService.register(new RegisterRequest(
                "test@example.com",
                "password123",
                "Alice",
                "master-key-123"
        )))
                .isInstanceOf(ApiException.class)
                .extracting(exception -> ((ApiException) exception).getCode())
                .isEqualTo("LOGIN_TAKEN");
    }

    @Test
    void authenticateUpgradesLegacyPasswordHash() {
        User user = user("u1", "legacy-hash");
        User upgraded = user("u1", "bcrypt-password");
        when(userRepository.findByLogin("test@example.com")).thenReturn(Optional.of(user));
        when(passwordService.matchesPassword("password123", "legacy-hash")).thenReturn(true);
        when(passwordService.needsUpgrade("legacy-hash")).thenReturn(true);
        when(passwordService.encode("password123")).thenReturn("bcrypt-password");
        when(userRepository.findById("u1")).thenReturn(Optional.of(upgraded));

        User authenticated = userService.authenticate("Test@Example.com", "password123");

        assertThat(authenticated.getPassword()).isEqualTo("bcrypt-password");
        verify(userRepository).updatePassword("u1", "bcrypt-password");
    }

    @Test
    void authenticateRejectsWrongPassword() {
        User user = user("u1", "bcrypt-password");
        when(userRepository.findByLogin("test@example.com")).thenReturn(Optional.of(user));
        when(passwordService.matchesPassword("wrong", "bcrypt-password")).thenReturn(false);

        assertThatThrownBy(() -> userService.authenticate("test@example.com", "wrong"))
                .isInstanceOf(ApiException.class)
                .satisfies(exception -> {
                    ApiException apiException = (ApiException) exception;
                    assertThat(apiException.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
                    assertThat(apiException.getCode()).isEqualTo("INVALID_CREDENTIALS");
                });
    }

    @Test
    void authenticateSimulatesCheckForUnknownLogin() {
        when(userRepository.findByLogin("missing@example.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.authenticate("missing@example.com", "password123"))
                .isInstanceOf(ApiException.class)
                .extracting(exception -> ((ApiException) exception).getCode())
                .isEqualTo("INVALID_CREDENTIALS");

        verify(passwordService).simulatePasswordCheck("password123");
    }

    @Test
    void resetPasswordRejectsUnknownLoginWithoutLeakingTiming() {
        when(userRepository.findByLogin("missing@example.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.resetPassword("missing@example.com", "master-key", "new-password"))
                .isInstanceOf(ApiException.class)
                .extracting(exception -> ((ApiException) exception).getCode())
                .isEqualTo("RESET_FAILED");

        verify(passwordService).simulatePasswordCheck("master-key");
    }

    @Test
    void resetPasswordUpdatesCredentialsAndRotatesApiKey() {        User user = user("u1", "old-bcrypt");
        user.setMasterKey("plain-master");
        User updated = user("u1", "new-bcrypt");
        updated.setMasterKey("new-master-bcrypt");
        updated.setKey("new-key");

        when(userRepository.findByLogin("test@example.com")).thenReturn(Optional.of(user));
        when(passwordService.matchesMasterKey("master-key-123", "plain-master")).thenReturn(true);
        when(passwordService.needsUpgrade("plain-master")).thenReturn(true);
        when(passwordService.encode("new-password")).thenReturn("new-bcrypt");
        when(passwordService.encode("master-key-123")).thenReturn("new-master-bcrypt");
        when(userRepository.findById("u1")).thenReturn(Optional.of(updated));
        when(tokenService.invalidated()).thenReturn(new SessionTokens("invalid-access", "invalid-refresh", 0L, "invalid-hash", 0L));

        User result = userService.resetPassword("test@example.com", "master-key-123", "new-password");

        assertThat(result.getPassword()).isEqualTo("new-bcrypt");
        assertThat(result.getMasterKey()).isEqualTo("new-master-bcrypt");

        ArgumentCaptor<String> keyCaptor = ArgumentCaptor.forClass(String.class);
        verify(userRepository).updateCredentials(
                eq("u1"),
                eq("new-bcrypt"),
                eq("new-master-bcrypt"),
                keyCaptor.capture()
        );
        assertThat(keyCaptor.getValue()).isNotBlank().isNotEqualTo("key-u1");
        verify(userRepository).updateSession("u1", "invalid-access", 0L, "invalid-hash", 0L);
    }

    @Test
    void startSessionIssuesAndPersistsTokens() {
        User user = user("u1", "bcrypt-password");
        SessionTokens tokens = new SessionTokens("access", "refresh", 1000L, "hash", 2000L);
        when(tokenService.issue()).thenReturn(tokens);

        AuthSession session = userService.startSession(user);

        assertThat(session.user()).isSameAs(user);
        assertThat(session.tokens()).isEqualTo(tokens);
        verify(userRepository).updateSession("u1", "access", 1000L, "hash", 2000L);
    }

    @Test
    void refreshSessionRotatesTokens() {
        User user = user("u1", "bcrypt-password");
        user.setRefreshExpiresAt(2000L);
        SessionTokens tokens = new SessionTokens("new-access", "new-refresh", 3000L, "new-hash", 4000L);
        when(tokenService.hash("refresh")).thenReturn("hash");
        when(userRepository.findByRefreshTokenHash("hash")).thenReturn(Optional.of(user));
        when(tokenService.isRefreshExpired(user)).thenReturn(false);
        when(tokenService.issue()).thenReturn(tokens);

        AuthSession session = userService.refreshSession("refresh");

        assertThat(session.tokens()).isEqualTo(tokens);
        verify(userRepository).updateSession("u1", "new-access", 3000L, "new-hash", 4000L);
    }

    @Test
    void refreshSessionRejectsExpiredToken() {
        User user = user("u1", "bcrypt-password");
        when(tokenService.hash("refresh")).thenReturn("hash");
        when(userRepository.findByRefreshTokenHash("hash")).thenReturn(Optional.of(user));
        when(tokenService.isRefreshExpired(user)).thenReturn(true);

        assertThatThrownBy(() -> userService.refreshSession("refresh"))
                .isInstanceOf(ApiException.class)
                .extracting(exception -> ((ApiException) exception).getCode())
                .isEqualTo("REFRESH_TOKEN_INVALID");
    }

    @Test
    void requireByKeyRejectsExpiredAccessToken() {
        User user = user("u1", "bcrypt-password");
        when(userRepository.findByKey("access")).thenReturn(Optional.of(user));
        when(tokenService.isAccessExpired(user)).thenReturn(true);

        assertThatThrownBy(() -> userService.requireByKey("access"))
                .isInstanceOf(ApiException.class)
                .extracting(exception -> ((ApiException) exception).getCode())
                .isEqualTo("TOKEN_EXPIRED");
    }

    private User user(String id, String password) {
        User user = new User();
        user.setId(id);
        user.setName("Alice");
        user.setLogin("test@example.com");
        user.setPassword(password);
        user.setKey("key-" + id);
        user.setTimeCreated(1_700_000_000_000L);
        return user;
    }
}
