package com.pawcare.notification;

import com.pawcare.common.ApiException;
import com.pawcare.common.PageResponse;
import com.pawcare.security.AuthContext;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/notifications")
@RequiredArgsConstructor
public class NotificationController {
    private final NotificationRepository repository;
    private final AuthContext auth;

    @GetMapping
    public PageResponse<Notification> list(@RequestParam(defaultValue = "0") int page,
                                           @RequestParam(defaultValue = "20") int size) {
        return PageResponse.of(repository.findByUserIdOrderByCreatedAtDesc(auth.userId(),
                PageRequest.of(page, Math.min(size, 100))));
    }

    @GetMapping("/unread-count")
    public Map<String, Long> unread() {
        return Map.of("count", repository.countByUserIdAndReadFalse(auth.userId()));
    }

    @PutMapping("/{id}/read")
    @Transactional
    public Notification markRead(@PathVariable UUID id) {
        Notification n = repository.findById(id).filter(x -> x.getUserId().equals(auth.userId()))
                .orElseThrow(() -> ApiException.notFound("Notification"));
        n.setRead(true);
        return n;
    }

    @PutMapping("/read-all")
    @Transactional
    public Map<String, Integer> markAll() {
        return Map.of("updated", repository.markAllRead(auth.userId()));
    }
}
