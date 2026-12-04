package com.demka.demkaserver.controllers;

import com.demka.demkaserver.dto.LongPollResponse;
import com.demka.demkaserver.dto.MessageDto;
import com.demka.demkaserver.dto.RoomEventDto;
import com.demka.demkaserver.entities.User;
import com.demka.demkaserver.security.CurrentUser;
import com.demka.demkaserver.services.LongPollService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Long polling обновлений.
 *
 * <p>Первый вызов без ts возвращает серверное время — это стартовый курсор.
 * Дальше клиент передаёт ts и ждёт новые сообщения до таймаута.</p>
 */
@Tag(name = "Long polling")
@RestController
@RequestMapping("/api/longpoll")
@RequiredArgsConstructor
public class LongPollController {

    private static final long MILLIS_THRESHOLD = 100_000_000_000L;

    private final LongPollService longPollService;

    @GetMapping
    public ResponseEntity<LongPollResponse> longPoll(@CurrentUser User user,
                                                     @RequestParam(defaultValue = "0") long ts) {
        long normalizedTs = ts > 0 && ts < MILLIS_THRESHOLD ? ts * 1000 : ts;

        if (normalizedTs <= 0) {
            return ResponseEntity.ok()
                    .cacheControl(CacheControl.noStore())
                    .body(new LongPollResponse(
                            List.of(),
                            List.of(),
                            List.of(),
                            longPollService.currentCursor()
                    ));
        }

        LongPollService.Updates updates = longPollService.waitForUpdates(user, normalizedTs);
        LongPollResponse response = new LongPollResponse(
                updates.messages().stream().map(MessageDto::from).toList(),
                updates.deletedMessageIds(),
                updates.roomEvents().stream().map(RoomEventDto::from).toList(),
                updates.ts()
        );

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(response);
    }
}
