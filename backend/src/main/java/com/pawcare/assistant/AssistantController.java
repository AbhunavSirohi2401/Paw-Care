package com.pawcare.assistant;

import com.pawcare.common.ApiException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Public site assistant. Rate-limited per IP in {@link com.pawcare.security.RateLimitFilter}. Messages are not stored. */
@RestController
@RequestMapping("/api/v1/assistant")
@RequiredArgsConstructor
public class AssistantController {
    public record ChatRequest(@NotBlank @Size(max = 500) String message) {}

    private final AssistantService assistant;

    @Value("${ASSISTANT_ENABLED:true}")
    private boolean enabled;

    @PostMapping("/chat")
    public AssistantService.Reply chat(@Valid @RequestBody ChatRequest req) {
        if (!enabled) throw ApiException.notFound("Assistant");
        return assistant.answer(req.message());
    }
}
