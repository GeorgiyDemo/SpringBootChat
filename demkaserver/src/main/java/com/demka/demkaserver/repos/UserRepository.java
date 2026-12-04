package com.demka.demkaserver.repos;

import com.demka.demkaserver.entities.User;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.data.mongodb.repository.Update;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * Репозиторий пользователей.
 */
public interface UserRepository extends MongoRepository<User, String> {

    Optional<User> findByLogin(String login);

    Optional<User> findByKey(String key);

    Optional<User> findByRefreshTokenHash(String refreshTokenHash);

    boolean existsByLogin(String login);

    boolean existsByName(String name);

    List<User> findByIdIn(Collection<String> ids);

    List<User> findByIdNotOrderByNameAsc(String id, Pageable pageable);

    List<User> findByIdNotAndNameContainingIgnoreCase(String id, String name, Pageable pageable);

    @Query("{ '_id' : ?0 }")
    @Update("{ '$set' : { 'password' : ?1 } }")
    void updatePassword(String id, String password);

    @Query("{ '_id' : ?0 }")
    @Update("{ '$set' : { 'key' : ?1, 'key_expires_at' : ?2, 'refresh_token_hash' : ?3, 'refresh_expires_at' : ?4 } }")
    void updateSession(String id, String key, Long keyExpiresAt, String refreshTokenHash, Long refreshExpiresAt);

    /**
     * Атомарно меняет пароль, мастер-ключ и API-ключ.
     * Смена ключа инвалидирует старые сессии после восстановления пароля.
     */
    @Query("{ '_id' : ?0 }")
    @Update("{ '$set' : { 'password' : ?1, 'master_key' : ?2, 'key' : ?3 } }")
    void updateCredentials(String id, String password, String masterKey, String key);
}
