package com.pawcare.disease.news;

import com.pawcare.disease.news.NewsFetcher.RawItem;
import com.pawcare.disease.news.NewsMatcher.Disease;
import com.pawcare.identity.UserRepository;
import com.pawcare.notification.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Periodically searches public news feeds for animal-disease headlines that name an Indian state, stores new ones
 * as unverified news, and sends at most one in-app notice per disease + state per day to opted-in users there.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DiseaseNewsService {
    private final NewsFetcher fetcher;
    private final DiseaseNewsRepository repo;
    private final UserRepository users;
    private final NotificationService notifications;

    @Value("${pawcare.news.enabled:true}")
    private boolean enabled;
    @Value("${pawcare.news.gdelt-enabled:false}")
    private boolean gdeltEnabled;
    @Value("${pawcare.news.max-age-days:14}")
    private int maxAgeDays;
    @Value("${pawcare.news.notify-max-age-hours:48}")
    private int notifyMaxAgeHours;

    private final AtomicBoolean running = new AtomicBoolean(false);
    private volatile Instant lastRunAt;
    private volatile String lastRunSummary = "Not run yet";

    @Scheduled(initialDelayString = "${pawcare.news.initial-delay:PT45S}", fixedDelayString = "${pawcare.news.interval:PT60M}")
    public void scheduled() {
        if (enabled) refresh();
    }

    /** Starts a refresh in the background; returns false if one is already running. */
    public boolean refreshAsync() {
        if (running.get()) return false;
        Thread.ofVirtual().name("news-refresh").start(this::refresh);
        return true;
    }

    public Map<String, Object> status() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("enabled", enabled);
        m.put("running", running.get());
        m.put("lastRunAt", lastRunAt);
        m.put("lastRunSummary", lastRunSummary);
        m.put("sources", gdeltEnabled ? List.of("Google News", "GDELT") : List.of("Google News"));
        return m;
    }

    public void refresh() {
        if (!running.compareAndSet(false, true)) return;
        int added = 0;
        List<String> errors = new ArrayList<>();
        try {
            for (Disease d : NewsMatcher.DISEASES) {
                try {
                    added += ingest(d, fetcher.googleNews(d.query()));
                } catch (Exception e) {
                    errors.add("Google News/" + d.name() + ": " + e.getMessage());
                }
                pause(1500);
                if (gdeltEnabled) {
                    try {
                        added += ingest(d, fetcher.gdelt(d.query()));
                    } catch (Exception e) {
                        errors.add("GDELT/" + d.name() + ": " + e.getMessage());
                    }
                    pause(6000);
                }
            }
            int removed = repo.deleteOlderThan(Instant.now().minus(Duration.ofDays(30)));
            lastRunSummary = added + " new item(s), " + removed + " expired"
                    + (errors.isEmpty() ? "" : ", " + errors.size() + " source error(s): " + errors.getFirst());
            log.info("Disease news refresh: {}", lastRunSummary);
        } catch (Exception e) {
            lastRunSummary = "Failed: " + e.getMessage();
            log.warn("Disease news refresh failed", e);
        } finally {
            lastRunAt = Instant.now();
            running.set(false);
        }
    }

    int ingest(Disease d, List<RawItem> items) {
        int added = 0;
        Instant oldest = Instant.now().minus(Duration.ofDays(maxAgeDays));
        for (RawItem it : items) {
            String title = NewsMatcher.stripPublisher(it.title(), it.publisher());
            if (title.isBlank() || title.length() > 500 || it.publishedAt().isBefore(oldest)) continue;
            if (!NewsMatcher.mentions(d, title) || !NewsMatcher.isSafeUrl(it.url())) continue;
            String state = NewsMatcher.detectState(title);
            if (state == null) continue;
            String key = NewsMatcher.titleKey(d.name(), title);
            if (repo.existsByUrl(it.url()) || repo.existsByTitleKey(key)) continue;

            DiseaseNews n = new DiseaseNews();
            n.setSource(it.source());
            n.setTitle(title);
            n.setUrl(it.url());
            n.setPublisher(it.publisher() == null ? null : it.publisher().substring(0, Math.min(200, it.publisher().length())));
            n.setPublishedAt(it.publishedAt());
            n.setDisease(d.name());
            n.setSpecies(new ArrayList<>(d.species()));
            n.setState(state);
            n.setTitleKey(key);
            try {
                repo.save(n);
            } catch (DataIntegrityViolationException dup) {
                continue;
            }
            added++;
            maybeNotify(n);
        }
        return added;
    }

    /** One notice per disease + state per 24 h, and only for fresh stories, so users are not flooded. */
    private void maybeNotify(DiseaseNews n) {
        Instant now = Instant.now();
        if (n.getPublishedAt().isBefore(now.minus(Duration.ofHours(notifyMaxAgeHours)))) return;
        if (repo.existsByDiseaseAndStateAndNotifiedTrueAndCreatedAtAfter(n.getDisease(), n.getState(), now.minus(Duration.ofHours(24)))) return;
        notifications.notifyAll(users.findAlertRecipients(n.getState(), n.getState()), "DISEASE_NEWS",
                "News report (not verified): " + n.getDisease() + " in " + n.getState(),
                n.getTitle() + (n.getPublisher() == null ? "" : " - " + n.getPublisher()), "/disease-alerts");
        n.setNotified(true);
        repo.save(n);
    }

    private static void pause(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
