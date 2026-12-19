package com.pawcare.notification;

import com.pawcare.config.AppProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Central notification module used by every other module. In-app notifications are stored in the database.
 * Email goes through Brevo's HTTP API when BREVO_API_KEY is set (works on hosts that block SMTP ports), otherwise through
 * SMTP when SMTP_HOST is set; with neither, nothing is sent and callers fall back to logging.
 * SMS / WhatsApp providers can be added behind this same service.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationService {
    private final NotificationRepository repository;
    private final ObjectProvider<JavaMailSender> mailSender;
    private final AppProperties props;

    @Value("${spring.mail.host:}")
    private String smtpHost;
    @Value("${BREVO_API_KEY:}")
    private String brevoApiKey;

    private final java.net.http.HttpClient http = java.net.http.HttpClient.newBuilder()
            .connectTimeout(java.time.Duration.ofSeconds(10)).build();
    private final com.fasterxml.jackson.databind.ObjectMapper json = new com.fasterxml.jackson.databind.ObjectMapper();

    public boolean emailConfigured() {
        return !brevoApiKey.isBlank() || (smtpHost != null && !smtpHost.isBlank());
    }

    public void notify(UUID userId, String type, String title, String message, String link) {
        Notification n = new Notification();
        n.setUserId(userId);
        n.setType(type);
        n.setTitle(title);
        n.setMessage(message);
        n.setLink(link);
        repository.save(n);
    }

    public void notifyAll(Collection<UUID> userIds, String type, String title, String message, String link) {
        repository.saveAll(userIds.stream().distinct().map(id -> {
            Notification n = new Notification();
            n.setUserId(id);
            n.setType(type);
            n.setTitle(title);
            n.setMessage(message);
            n.setLink(link);
            return n;
        }).toList());
    }

    /** Sends email asynchronously. Returns false when email is not configured. */
    public boolean email(String to, String subject, String body) {
        if (!brevoApiKey.isBlank()) {
            CompletableFuture.runAsync(() -> sendViaBrevo(to, subject, body));
            return true;
        }
        if (smtpHost == null || smtpHost.isBlank()) return false;
        JavaMailSender sender = mailSender.getIfAvailable();
        if (sender == null) return false;
        CompletableFuture.runAsync(() -> {
            try {
                SimpleMailMessage msg = new SimpleMailMessage();
                msg.setFrom(props.mailFrom());
                msg.setTo(to);
                msg.setSubject(subject);
                msg.setText(body);
                sender.send(msg);
            } catch (Exception e) {
                log.warn("Email to {} failed: {}", to, e.getMessage());
            }
        });
        return true;
    }

    private void sendViaBrevo(String to, String subject, String body) {
        try {
            String payload = json.writeValueAsString(java.util.Map.of(
                    "sender", java.util.Map.of("name", "PawCare", "email", props.mailFrom()),
                    "to", java.util.List.of(java.util.Map.of("email", to)),
                    "subject", subject,
                    "textContent", body));
            var req = java.net.http.HttpRequest.newBuilder(java.net.URI.create("https://api.brevo.com/v3/smtp/email"))
                    .timeout(java.time.Duration.ofSeconds(20))
                    .header("api-key", brevoApiKey)
                    .header("Content-Type", "application/json")
                    .header("Accept", "application/json")
                    .POST(java.net.http.HttpRequest.BodyPublishers.ofString(payload)).build();
            var res = http.send(req, java.net.http.HttpResponse.BodyHandlers.ofString());
            if (res.statusCode() >= 300) {
                log.warn("Brevo email to {} failed: HTTP {} {}", to, res.statusCode(),
                        res.body().length() > 300 ? res.body().substring(0, 300) : res.body());
            }
        } catch (Exception e) {
            log.warn("Brevo email to {} failed: {}", to, e.getMessage());
        }
    }
}
