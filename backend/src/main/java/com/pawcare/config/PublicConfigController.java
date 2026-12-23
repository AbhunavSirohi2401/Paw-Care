package com.pawcare.config;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/** Runtime settings the UI needs (so one build works for demo and real deployments). */
@RestController
@RequiredArgsConstructor
public class PublicConfigController {
    private final AppProperties props;

    @Value("${ASSISTANT_ENABLED:true}")
    private boolean assistantEnabled;

    @GetMapping("/api/v1/meta/config")
    public Map<String, Object> config() {
        return Map.of("demoMode", props.demoMode(), "assistantEnabled", assistantEnabled,
                "supportEmail", props.supportEmail() == null ? "" : props.supportEmail());
    }
}
