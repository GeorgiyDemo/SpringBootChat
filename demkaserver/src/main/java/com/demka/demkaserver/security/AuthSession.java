package com.demka.demkaserver.security;

import com.demka.demkaserver.entities.User;

/**
 * Пользователь и выданные ему токены.
 */
public record AuthSession(User user, SessionTokens tokens) {
}
