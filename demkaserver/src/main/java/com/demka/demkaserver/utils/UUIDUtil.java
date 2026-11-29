package com.demka.demkaserver.utils;

import java.util.UUID;

/**
 * Генерация идентификаторов и API-ключей.
 */
public final class UUIDUtil {

    private UUIDUtil() {
    }

    public static String newId() {
        return UUID.randomUUID().toString().replace("-", "");
    }

    public static String newKey() {
        return UUID.randomUUID().toString().replace("-", "");
    }
}
