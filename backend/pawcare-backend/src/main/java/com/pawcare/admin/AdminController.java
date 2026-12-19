package com.pawcare.admin;

import com.pawcare.adoption.AdoptionListingRepository;
import com.pawcare.appointment.Appointment;
import com.pawcare.appointment.AppointmentRepository;
import com.pawcare.audit.AuditLog;
import com.pawcare.audit.AuditLogRepository;
import com.pawcare.audit.AuditService;
import com.pawcare.common.ApiException;
import com.pawcare.common.Enums.OrgType;
import com.pawcare.common.Enums.Role;
import com.pawcare.common.Enums.VerificationStatus;
import com.pawcare.common.PageResponse;
import com.pawcare.common.Strings;
import com.pawcare.community.CommunityPost;
import com.pawcare.community.CommunityPostRepository;
import com.pawcare.disease.DiseaseAlertRepository;
import com.pawcare.disease.DiseaseReportRepository;
import com.pawcare.doctor.Doctor;
import com.pawcare.doctor.DoctorRepository;
import com.pawcare.identity.AuthDtos.UserResponse;
import com.pawcare.identity.RefreshTokenRepository;
import com.pawcare.identity.User;
import com.pawcare.identity.UserRepository;
import com.pawcare.marketplace.Listing;
import com.pawcare.marketplace.ListingReportRepository;
import com.pawcare.marketplace.ListingRepository;
import com.pawcare.notification.NotificationService;
import com.pawcare.organization.Organization;
import com.pawcare.organization.OrganizationRepository;
import com.pawcare.pet.PetRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class AdminController {
    public record VerificationRequest(@NotBlank String status, @Size(max = 2000) String notes) {}

    public record RolesRequest(@NotEmpty Set<Role> roles) {}

    public record ModerateRequest(@NotBlank String status, @Size(max = 2000) String notes) {}

    private final UserRepository users;
    private final RefreshTokenRepository refreshTokens;
    private final DoctorRepository doctors;
    private final OrganizationRepository orgs;
    private final PetRepository pets;
    private final AppointmentRepository appointments;
    private final ListingRepository listings;
    private final ListingReportRepository listingReports;
    private final AdoptionListingRepository adoptionListings;
    private final DiseaseReportRepository diseaseReports;
    private final DiseaseAlertRepository diseaseAlerts;
    private final CommunityPostRepository posts;
    private final AuditLogRepository auditLogs;
    private final AuditService audit;
    private final NotificationService notifications;

    /** Public landing-page stats. */
    @GetMapping("/stats/public")
    public Map<String, Long> publicStats() {
        return Map.of(
                "doctors", doctors.countByVerificationStatus(VerificationStatus.VERIFIED),
                "hospitals", orgs.countByTypeAndVerificationStatus(OrgType.HOSPITAL, VerificationStatus.VERIFIED),
                "laboratories", orgs.countByTypeAndVerificationStatus(OrgType.LABORATORY, VerificationStatus.VERIFIED),
                "adoptable", adoptionListings.countByStatus("AVAILABLE"),
                "activeAlerts", diseaseAlerts.countByPublishedTrueAndStatusNot("RESOLVED"));
    }

    @GetMapping("/meta/enums")
    public Map<String, Object> enums() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("animalTypes", List.of("DOG", "CAT", "BIRD", "RABBIT", "FISH", "HAMSTER", "GUINEA_PIG", "TURTLE", "HORSE", "COW", "GOAT", "OTHER"));
        m.put("consultationTypes", List.of("IN_CLINIC", "HOME_VISIT", "ONLINE"));
        m.put("orgTypes", OrgType.values());
        m.put("recordTypes", List.of("CONSULTATION", "VACCINATION", "LAB_REPORT", "SURGERY", "ALLERGY", "MEDICATION", "WEIGHT", "DOCUMENT", "NOTE"));
        m.put("reminderTypes", List.of("VACCINATION", "BOOSTER", "DEWORMING", "CHECKUP", "FOLLOW_UP", "MEDICATION"));
        m.put("serviceCategories", List.of("GROOMING", "BATHING", "TRAINING", "BOARDING", "WALKING", "SITTING", "TRANSPORT"));
        m.put("testCategories", List.of("BLOOD", "URINE", "STOOL", "XRAY", "ULTRASOUND", "OTHER"));
        m.put("articleCategories", List.of("NUTRITION", "VACCINATION", "PREVENTIVE_CARE", "HEALTH_CONDITIONS", "TRAINING", "WELFARE", "RESPONSIBLE_OWNERSHIP"));
        return m;
    }

    @GetMapping("/admin/stats")
    @PreAuthorize("hasRole('ADMIN')")
    public Map<String, Object> stats() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("users", users.count());
        m.put("pets", pets.count());
        m.put("doctorsVerified", doctors.countByVerificationStatus(VerificationStatus.VERIFIED));
        m.put("doctorsPending", doctors.countByVerificationStatus(VerificationStatus.PENDING));
        m.put("organizations", orgs.count());
        m.put("appointmentsUpcoming", appointments.countByStatusIn(Appointment.ACTIVE));
        m.put("appointmentsCompleted", appointments.countByStatusIn(Set.of("COMPLETED")));
        m.put("listingsPending", listings.countByStatus("PENDING_APPROVAL"));
        m.put("listingsSuspended", listings.countByStatus("SUSPENDED"));
        m.put("diseaseReportsOpen", diseaseReports.countByStatusIn(Set.of("SUBMITTED", "UNDER_REVIEW")));
        m.put("activeAlerts", diseaseAlerts.countByPublishedTrueAndStatusNot("RESOLVED"));
        return m;
    }

    // ---------- verification ----------
    @GetMapping("/admin/verifications")
    @PreAuthorize("hasRole('ADMIN')")
    public Map<String, Object> pendingVerifications() {
        return Map.of("doctors", doctors.findByVerificationStatusOrderByCreatedAtAsc(VerificationStatus.PENDING),
                "organizations", orgs.findByVerificationStatusOrderByCreatedAtAsc(VerificationStatus.PENDING));
    }

    @PutMapping("/admin/doctors/{id}/verification")
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public Doctor verifyDoctor(@PathVariable UUID id, @Valid @RequestBody VerificationRequest req) {
        Doctor d = doctors.findById(id).orElseThrow(() -> ApiException.notFound("Doctor"));
        VerificationStatus s = VerificationStatus.valueOf(req.status());
        d.setVerificationStatus(s);
        d.setVerificationNotes(req.notes());
        audit.log("DOCTOR_VERIFICATION", "Doctor", id, s + (req.notes() == null ? "" : ": " + req.notes()));
        notifications.notify(d.getUserId(), "VERIFICATION", "Doctor profile " + s.name().toLowerCase(),
                s == VerificationStatus.VERIFIED ? "Your profile is live. Pet owners can now book you."
                        : "Reason: " + (req.notes() == null ? "Please contact support" : req.notes()), "/doctor/profile");
        return d;
    }

    @PutMapping("/admin/organizations/{id}/verification")
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public Organization verifyOrg(@PathVariable UUID id, @Valid @RequestBody VerificationRequest req) {
        Organization o = orgs.findById(id).orElseThrow(() -> ApiException.notFound("Organization"));
        VerificationStatus s = VerificationStatus.valueOf(req.status());
        o.setVerificationStatus(s);
        o.setVerificationNotes(req.notes());
        audit.log("ORGANIZATION_VERIFICATION", "Organization", id, s + (req.notes() == null ? "" : ": " + req.notes()));
        notifications.notify(o.getOwnerId(), "VERIFICATION", o.getName() + " " + s.name().toLowerCase(),
                s == VerificationStatus.VERIFIED ? "Your organization is now publicly visible."
                        : "Reason: " + (req.notes() == null ? "Please contact support" : req.notes()), "/organization");
        return o;
    }

    // ---------- users ----------
    @GetMapping("/admin/users")
    @PreAuthorize("hasRole('ADMIN')")
    public PageResponse<UserResponse> listUsers(@RequestParam(required = false) String q,
                                                @RequestParam(defaultValue = "0") int page) {
        return PageResponse.of(users.search(Strings.like(q), PageRequest.of(page, 25)), UserResponse::of);
    }

    @PutMapping("/admin/users/{id}/roles")
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public UserResponse setRoles(@PathVariable UUID id, @Valid @RequestBody RolesRequest req) {
        User u = users.findById(id).orElseThrow(() -> ApiException.notFound("User"));
        Set<Role> before = new HashSet<>(u.getRoles());
        u.getRoles().clear();
        u.getRoles().addAll(req.roles());
        refreshTokens.revokeAllForUser(id);
        audit.log("USER_ROLES_CHANGED", "User", id, before + " -> " + req.roles());
        return UserResponse.of(u);
    }

    @PutMapping("/admin/users/{id}/active")
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public UserResponse setActive(@PathVariable UUID id, @RequestBody Map<String, Boolean> body) {
        User u = users.findById(id).orElseThrow(() -> ApiException.notFound("User"));
        boolean active = Boolean.TRUE.equals(body.get("active"));
        u.setActive(active);
        if (!active) refreshTokens.revokeAllForUser(id);
        audit.log(active ? "USER_ACTIVATED" : "USER_DEACTIVATED", "User", id, null);
        return UserResponse.of(u);
    }

    // ---------- moderation ----------
    @GetMapping("/admin/listings")
    @PreAuthorize("hasRole('ADMIN')")
    public List<Map<String, Object>> listingsForModeration(@RequestParam(defaultValue = "PENDING_APPROVAL") String status) {
        return listings.findByStatusOrderByCreatedAtAsc(status).stream().map(l -> Map.<String, Object>of(
                "listing", l, "reports", listingReports.findByListingIdOrderByCreatedAtDesc(l.getId()))).toList();
    }

    @PutMapping("/admin/listings/{id}/moderate")
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public Listing moderate(@PathVariable UUID id, @Valid @RequestBody ModerateRequest req) {
        Listing l = listings.findById(id).orElseThrow(() -> ApiException.notFound("Listing"));
        if (!Set.of("APPROVED", "REJECTED", "SUSPENDED").contains(req.status())) throw ApiException.badRequest("Invalid status");
        l.setStatus(req.status());
        l.setModerationNotes(req.notes());
        if ("APPROVED".equals(req.status())) l.setExpiresAt(LocalDate.now().plusDays(60));
        audit.log("LISTING_MODERATED", "Listing", id, req.status());
        notifications.notify(l.getSellerId(), "MODERATION", "Listing " + req.status().toLowerCase(),
                l.getTitle() + (req.notes() == null ? "" : ": " + req.notes()), "/marketplace/mine");
        return l;
    }

    @GetMapping("/admin/posts/reported")
    @PreAuthorize("hasRole('ADMIN')")
    public List<CommunityPost> reportedPosts() {
        return posts.findByReportCountGreaterThanOrderByReportCountDesc(0);
    }

    @PutMapping("/admin/posts/{id}/hidden")
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public CommunityPost hidePost(@PathVariable UUID id, @RequestBody Map<String, Boolean> body) {
        CommunityPost p = posts.findById(id).orElseThrow(() -> ApiException.notFound("Post"));
        p.setHidden(Boolean.TRUE.equals(body.get("hidden")));
        if (!p.isHidden()) p.setReportCount(0);
        audit.log("POST_MODERATED", "CommunityPost", id, "hidden=" + p.isHidden());
        return p;
    }

    @GetMapping("/admin/audit-logs")
    @PreAuthorize("hasRole('ADMIN')")
    public PageResponse<AuditLog> auditLogs(@RequestParam(defaultValue = "0") int page) {
        return PageResponse.of(auditLogs.findAllByOrderByCreatedAtDesc(PageRequest.of(page, 50)));
    }
}
