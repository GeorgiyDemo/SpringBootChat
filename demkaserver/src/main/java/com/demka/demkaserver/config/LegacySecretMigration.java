package com.demka.demkaserver.config;

import com.demka.demkaserver.entities.User;
import com.demka.demkaserver.security.PasswordService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Убирает открытые мастер-ключи из старых документов: заменяет их на BCrypt-SHA256.
 * Пароли, хешированные старым SHA-256, обновляются при первом успешном входе,
 * потому что исходный пароль в открытом виде недоступен.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class LegacySecretMigration implements InitializingBean {

    private final MongoTemplate mongoTemplate;
    private final PasswordService passwordService;

    @Override
    public void afterPropertiesSet() {
        Query query = new Query(Criteria.where("master_key").exists(true).ne(null));
        List<User> users = mongoTemplate.find(query, User.class, "Users");
        int updated = 0;

        for (User user : users) {
            if (user.getMasterKey() == null || passwordService.isHashed(user.getMasterKey())) {
                continue;
            }

            mongoTemplate.updateFirst(
                    Query.query(Criteria.where("_id").is(user.getId())),
                    new Update().set("master_key", passwordService.encode(user.getMasterKey())),
                    "Users"
            );
            updated++;
        }

        if (updated > 0) {
            log.info("Захешировано {} старых мастер-ключей", updated);
        }
    }
}
