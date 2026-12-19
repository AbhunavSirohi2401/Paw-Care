package com.pawcare.disease;

import com.pawcare.audit.AuditService;
import com.pawcare.common.ApiException;
import com.pawcare.common.Enums.Role;
import com.pawcare.common.Strings;
import com.pawcare.identity.UserRepository;
import com.pawcare.notification.NotificationService;
import com.pawcare.security.AuthContext;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Animal Health Alerts & Disease Awareness. Reports are reviewed by a Disease Information Manager; only reviewed
 * alerts are published, and suspected concerns are always labelled separately from confirmed outbreaks.
 */
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class DiseaseController {
    public record ReportRequest(@NotBlank String animalType, @Size(max = 160) String suspectedDisease,
                                @NotBlank @Size(max = 4000) String symptoms, @Size(max = 300) String location,
                                @NotBlank @Size(max = 80) String city, @NotBlank @Size(max = 80) String state,
                                @Min(1) @Max(100000) int affectedCount, @NotNull @PastOrPresent LocalDate dateObserved,
                                @Size(max = 4000) String supportingInfo, @Size(max = 500) String photoUrl) {}

    public record ReviewRequest(@NotBlank @Pattern(regexp = "UNDER_REVIEW|SUSPECTED|VERIFIED|CONFIRMED|RESOLVED|REJECTED") String status,
                                @Size(max = 4000) String notes) {}

    public record AlertRequest(UUID reportId, @NotBlank @Size(max = 200) String title,
                               @NotBlank @Size(max = 160) String diseaseName, List<String> species,
                               @Size(max = 4000) String symptoms, @Size(max = 4000) String transmission,
                               @Size(max = 4000) String preventiveMeasures, @Size(max = 4000) String vaccinationInfo,
                               @Size(max = 4000) String recommendedActions, @Size(max = 80) String city,
                               @NotBlank @Size(max = 80) String state, @Size(max = 200) String regionLabel,
                               @NotBlank @Pattern(regexp = "SUSPECTED|VERIFIED|CONFIRMED") String status,
                               @NotBlank @Pattern(regexp = "LOW|MEDIUM|HIGH") String severity, List<String> sources) {}

    private static final Set<String> OPEN = Set.of("SUBMITTED", "UNDER_REVIEW", "SUSPECTED");

    private final DiseaseReportRepository reports;
    private final DiseaseAlertRepository alerts;
    private final UserRepository users;
    private final NotificationService notifications;
    private final AuditService audit;
    private final AuthContext auth;

    // ---------- reports ----------
    @PostMapping("/disease-reports")
    @ResponseStatus(HttpStatus.CREATED)
    public DiseaseReport submit(@Valid @RequestBody ReportRequest req) {
        DiseaseReport r = new DiseaseReport();
        r.setReporterId(auth.userId());
        r.setReporterName(auth.name());
        r.setAnimalType(req.animalType());
        r.setSuspectedDisease(req.suspectedDisease());
        r.setSymptoms(req.symptoms());
        r.setLocation(req.location());
        r.setCity(req.city());
        r.setState(req.state());
        r.setAffectedCount(req.affectedCount());
        r.setDateObserved(req.dateObserved());
        r.setSupportingInfo(req.supportingInfo());
        r.setPhotoUrl(req.photoUrl());
        r.setStatus("SUBMITTED");
        reports.save(r);
        notifications.notifyAll(users.findIdsByRole(Role.DISEASE_MANAGER), "DISEASE_REPORT", "New disease report to review",
                req.animalType() + " - " + (req.suspectedDisease() == null ? "unknown illness" : req.suspectedDisease())
                        + " in " + req.city() + ", " + req.state(), "/disease-alerts/manage");
        return r;
    }

    @GetMapping("/disease-reports")
    public List<DiseaseReport> listReports(@RequestParam(required = false) String scope) {
        if ("all".equals(scope)) {
            auth.requireRole(Role.DISEASE_MANAGER);
            return reports.findAllByOrderByCreatedAtDesc();
        }
        if ("open".equals(scope)) {
            auth.requireRole(Role.DISEASE_MANAGER);
            return reports.findByStatusInOrderByCreatedAtDesc(OPEN);
        }
        return reports.findByReporterIdOrderByCreatedAtDesc(auth.userId());
    }

    @PutMapping("/disease-reports/{id}/review")
    @Transactional
    public DiseaseReport review(@PathVariable UUID id, @Valid @RequestBody ReviewRequest req) {
        auth.requireRole(Role.DISEASE_MANAGER);
        DiseaseReport r = reports.findById(id).orElseThrow(() -> ApiException.notFound("Report"));
        r.setStatus(req.status());
        r.setReviewerNotes(req.notes());
        r.setReviewedBy(auth.userId());
        audit.log("DISEASE_REPORT_REVIEWED", "DiseaseReport", id, req.status());
        notifications.notify(r.getReporterId(), "DISEASE_REPORT", "Your disease report was reviewed",
                "Status: " + req.status().replace('_', ' ').toLowerCase(), "/disease-alerts");
        return r;
    }

    // ---------- alerts ----------
    @GetMapping("/disease-alerts")
    public List<DiseaseAlert> publicAlerts(@RequestParam(defaultValue = "active") String view,
                                           @RequestParam(required = false) String state) {
        return alerts.findPublic("active".equals(view), "historical".equals(view), Strings.like(state));
    }

    @GetMapping("/disease-alerts/{id}")
    public DiseaseAlert get(@PathVariable String id) {
        if ("manage".equals(id)) throw ApiException.notFound("Alert");
        DiseaseAlert a = alerts.findById(UUID.fromString(id)).orElseThrow(() -> ApiException.notFound("Alert"));
        if (!a.isPublished() && !auth.hasRole(Role.DISEASE_MANAGER) && !auth.isAdmin()) throw ApiException.notFound("Alert");
        return a;
    }

    @GetMapping("/disease-alerts/manage/all")
    public List<DiseaseAlert> manageAll() {
        auth.requireRole(Role.DISEASE_MANAGER);
        return alerts.findAllByOrderByUpdatedAtDesc();
    }

    @PostMapping("/disease-alerts")
    @ResponseStatus(HttpStatus.CREATED)
    public DiseaseAlert create(@Valid @RequestBody AlertRequest req) {
        auth.requireRole(Role.DISEASE_MANAGER);
        DiseaseAlert a = new DiseaseAlert();
        apply(a, req);
        a.setPublished(false);
        alerts.save(a);
        audit.log("DISEASE_ALERT_DRAFTED", "DiseaseAlert", a.getId(), a.getStatus());
        return a;
    }

    @PutMapping("/disease-alerts/{id}")
    @Transactional
    public DiseaseAlert update(@PathVariable UUID id, @Valid @RequestBody AlertRequest req) {
        auth.requireRole(Role.DISEASE_MANAGER);
        DiseaseAlert a = alerts.findById(id).orElseThrow(() -> ApiException.notFound("Alert"));
        apply(a, req);
        requireSourcesForConfirmed(a);
        return a;
    }

    @PutMapping("/disease-alerts/{id}/verify")
    @Transactional
    public DiseaseAlert verify(@PathVariable UUID id, @RequestBody Map<String, String> body) {
        auth.requireRole(Role.DISEASE_MANAGER);
        DiseaseAlert a = alerts.findById(id).orElseThrow(() -> ApiException.notFound("Alert"));
        String status = body.getOrDefault("status", "VERIFIED");
        if (!Set.of("SUSPECTED", "VERIFIED", "CONFIRMED", "RESOLVED").contains(status)) throw ApiException.badRequest("Invalid status");
        a.setStatus(status);
        requireSourcesForConfirmed(a);
        audit.log("DISEASE_ALERT_STATUS", "DiseaseAlert", id, status);
        if (a.isPublished()) notifyRegion(a, "Alert updated: ");
        return a;
    }

    @PutMapping("/disease-alerts/{id}/publish")
    @Transactional
    public DiseaseAlert publish(@PathVariable UUID id) {
        auth.requireRole(Role.DISEASE_MANAGER);
        DiseaseAlert a = alerts.findById(id).orElseThrow(() -> ApiException.notFound("Alert"));
        requireSourcesForConfirmed(a);
        if (a.isPublished()) throw ApiException.conflict("Alert is already published");
        a.setPublished(true);
        a.setPublishedAt(Instant.now());
        a.setPublishedBy(auth.userId());
        audit.log("DISEASE_ALERT_PUBLISHED", "DiseaseAlert", id, a.getStatus() + " " + a.getState());
        notifyRegion(a, "");
        return a;
    }

    @PutMapping("/disease-alerts/{id}/unpublish")
    @Transactional
    public DiseaseAlert unpublish(@PathVariable UUID id) {
        auth.requireRole(Role.DISEASE_MANAGER);
        DiseaseAlert a = alerts.findById(id).orElseThrow(() -> ApiException.notFound("Alert"));
        a.setPublished(false);
        audit.log("DISEASE_ALERT_UNPUBLISHED", "DiseaseAlert", id, null);
        return a;
    }

    private void notifyRegion(DiseaseAlert a, String prefix) {
        String label = switch (a.getStatus()) {
            case "CONFIRMED" -> "Confirmed";
            case "VERIFIED" -> "Verified";
            case "RESOLVED" -> "Resolved";
            default -> "Suspected (not confirmed)";
        };
        notifications.notifyAll(users.findAlertRecipients(a.getState(), a.getCity() == null ? "" : a.getCity()),
                "DISEASE_ALERT", prefix + label + ": " + a.getDiseaseName(),
                a.getTitle() + " - " + (a.getRegionLabel() == null ? a.getState() : a.getRegionLabel()),
                "/disease-alerts/" + a.getId());
    }

    private static void requireSourcesForConfirmed(DiseaseAlert a) {
        if ("CONFIRMED".equals(a.getStatus()) && (a.getSources() == null || a.getSources().isEmpty())) {
            throw ApiException.badRequest("A CONFIRMED alert must cite at least one authoritative source");
        }
    }

    private static void apply(DiseaseAlert a, AlertRequest r) {
        a.setReportId(r.reportId());
        a.setTitle(r.title());
        a.setDiseaseName(r.diseaseName());
        a.setSpecies(r.species() == null ? new ArrayList<>() : new ArrayList<>(r.species()));
        a.setSymptoms(r.symptoms());
        a.setTransmission(r.transmission());
        a.setPreventiveMeasures(r.preventiveMeasures());
        a.setVaccinationInfo(r.vaccinationInfo());
        a.setRecommendedActions(r.recommendedActions());
        a.setCity(r.city());
        a.setState(r.state());
        a.setRegionLabel(r.regionLabel());
        a.setStatus(r.status());
        a.setSeverity(r.severity());
        a.setSources(r.sources() == null ? new ArrayList<>() : new ArrayList<>(r.sources().stream()
                .filter(s -> s != null && !s.isBlank()).toList()));
    }
}
