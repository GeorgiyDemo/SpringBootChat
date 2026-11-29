package com.demka.demkaserver.entities;

/**
 * Документ, у которого время создания хранится в UNIX-миллисекундах.
 * Нужен для одноразовой миграции старых данных, где время было в секундах.
 */
public interface Timestamped {

    Long getTimeCreated();

    void setTimeCreated(Long timeCreated);
}
