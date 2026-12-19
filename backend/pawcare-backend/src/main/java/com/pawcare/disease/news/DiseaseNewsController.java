package com.pawcare.disease.news;

import com.pawcare.audit.AuditService;
import com.pawcare.common.ApiException;
import com.pawcare.common.Enums.Role;
import com.pawcare.common.Strings;
import com.pawcare.disease.DiseaseAlert;
import com.pawcare.disease.DiseaseAlertRepository;
import com.pawcare.security.AuthContext;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/disease-news")
@RequiredArgsConstructor
public class DiseaseNewsController {
    private final DiseaseNewsRepository repo;
    private final DiseaseAlertRepository alerts;
    private final DiseaseNewsService service;
    private final AuditService audit;
    private final AuthContext auth;

    /** Public: recent unverified news items, optionally filtered by state. */
    @GetMapping
    public List<DiseaseNews> list(@RequestParam(required = false) String state) {
        return repo.findPublic(Strings.like(state), Instant.now().minus(Duration.ofDays(14)), PageRequest.of(0, 60));
    }

    @GetMapping("/manage")
    public Map<String, Object> manage() {
        auth.requireRole(Role.DISEASE_MANAGER);
        Map<String, Object> m = new LinkedHashMap<>(service.status());
        m.put("items", repo.findByStatusOrderByPublishedAtDesc("NEW"));
        return m;
    }

    @PostMapping("/refresh")
    public Map<String, Object> refresh() {
        auth.requireRole(Role.DISEASE_MANAGER);
        return Map.of("started", service.refreshAsync());
    }

    @PutMapping("/{id}/dismiss")
    @Transactional
    public DiseaseNews dismiss(@PathVariable UUID id) {
        auth.requireRole(Role.DISEASE_MANAGER);
        DiseaseNews n = repo.findById(id).orElseThrow(() -> ApiException.notFound("News item"));
        n.setStatus("DISMISSED");
        audit.log("DISEASE_NEWS_DISMISSED", "DiseaseNews", id, n.getTitle());
        return n;
    }

    /** Creates an unpublished SUSPECTED alert draft from the news item, with the article as its first source. */
    @PutMapping("/{id}/promote")
    @Transactional
    public DiseaseAlert promote(@PathVariable UUID id) {
        auth.requireRole(Role.DISEASE_MANAGER);
        DiseaseNews n = repo.findById(id).orElseThrow(() -> ApiException.notFound("News item"));
        if (n.getAlertId() != null) {
            return alerts.findById(n.getAlertId()).orElseThrow(() -> ApiException.notFound("Alert"));
        }
        DiseaseAlert a = new DiseaseAlert();
        a.setTitle(("News report: " + n.getDisease() + " in " + n.getState()).substring(0,
                Math.min(200, ("News report: " + n.getDisease() + " in " + n.getState()).length())));
        a.setDiseaseName(n.getDisease().length() > 160 ? n.getDisease().substring(0, 160) : n.getDisease());
        a.setSpecies(new ArrayList<>(n.getSpecies()));
        a.setState(n.getState());
        a.setStatus("SUSPECTED");
        a.setSeverity("MEDIUM");
        a.setSources(new ArrayList<>(List.of((n.getPublisher() == null ? "News report" : n.getPublisher()) + ": " + n.getUrl())));
        a.setRecommendedActions("Based on a news report that PawCare has not yet verified. Contact your veterinarian if your animal shows symptoms, and follow advisories from your State Animal Husbandry Department.");
        a.setPublished(false);
        alerts.save(a);
        n.setStatus("PROMOTED");
        n.setAlertId(a.getId());
        audit.log("DISEASE_NEWS_PROMOTED", "DiseaseNews", id, a.getId().toString());
        return a;
    }
}
