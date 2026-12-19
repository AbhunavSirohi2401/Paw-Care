package com.pawcare.adoption;

import com.pawcare.audit.AuditService;
import com.pawcare.common.ApiException;
import com.pawcare.common.Enums.OrgType;
import com.pawcare.common.Enums.VerificationStatus;
import com.pawcare.common.Strings;
import com.pawcare.notification.NotificationService;
import com.pawcare.organization.OrgAccess;
import com.pawcare.organization.Organization;
import com.pawcare.organization.OrganizationMember;
import com.pawcare.organization.OrganizationMemberRepository;
import com.pawcare.organization.OrganizationRepository;
import com.pawcare.security.AuthContext;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class AdoptionController {
    public record AdoptionListingRequest(@NotNull UUID organizationId,
                                         @NotBlank @Pattern(regexp = "ADOPTION|FOSTER") String kind,
                                         @NotBlank @Size(max = 80) String name, @NotBlank String animalType,
                                         @Size(max = 80) String breed, @Min(0) @Max(400) Integer ageMonths, String gender,
                                         @Size(max = 2000) String healthStatus, @Size(max = 2000) String vaccinationDetails,
                                         @Size(max = 4000) String rescueBackground, @NotBlank @Size(max = 80) String city,
                                         @Size(max = 2000) String requirements, @Size(max = 500) String photoUrl) {}

    public record ApplicationRequest(@NotNull UUID listingId, @NotBlank @Size(max = 4000) String message,
                                     @Size(max = 40) String homeType, boolean hasOtherPets, @Size(max = 30) String phone) {}

    public record ApplicationUpdate(@NotBlank String status, @Size(max = 2000) String notes) {}

    public record LostFoundRequest(@NotBlank @Pattern(regexp = "LOST|FOUND") String postType, @NotBlank String animalType,
                                   @Size(max = 80) String petName, @NotBlank @Size(max = 4000) String description,
                                   @Size(max = 300) String lastSeenLocation, @NotBlank @Size(max = 80) String city,
                                   LocalDate seenAt, @NotBlank @Size(max = 30) String contactPhone,
                                   @Size(max = 500) String photoUrl) {}

    private static final Set<String> ORG_STATUSES = Set.of("UNDER_REVIEW", "INTERVIEW_SCHEDULED", "APPROVED", "REJECTED", "COMPLETED");

    private final AdoptionListingRepository listings;
    private final AdoptionApplicationRepository applications;
    private final LostFoundRepository lostFound;
    private final OrganizationRepository orgs;
    private final OrganizationMemberRepository members;
    private final OrgAccess orgAccess;
    private final NotificationService notifications;
    private final AuditService audit;
    private final AuthContext auth;

    // ---------- adoption listings ----------
    @GetMapping("/adoption/listings")
    public List<AdoptionListing> search(@RequestParam(required = false) String kind,
                                        @RequestParam(required = false) String animalType,
                                        @RequestParam(required = false) String city) {
        return listings.searchPublic(Strings.trimToNull(kind), Strings.trimToNull(animalType), Strings.like(city));
    }

    @GetMapping("/adoption/listings/{id}")
    public AdoptionListing get(@PathVariable UUID id) {
        return listings.findById(id).orElseThrow(() -> ApiException.notFound("Listing"));
    }

    @GetMapping("/organizations/{orgId}/adoption-listings")
    public List<AdoptionListing> orgListings(@PathVariable UUID orgId) {
        orgAccess.requireMember(orgId);
        return listings.findByOrganizationIdOrderByCreatedAtDesc(orgId);
    }

    @PostMapping("/adoption/listings")
    @ResponseStatus(HttpStatus.CREATED)
    public AdoptionListing create(@Valid @RequestBody AdoptionListingRequest req) {
        orgAccess.requireMember(req.organizationId());
        Organization org = orgs.findById(req.organizationId()).orElseThrow(() -> ApiException.notFound("Organization"));
        if (org.getType() != OrgType.WELFARE_HUB) throw ApiException.badRequest("Only animal welfare hubs can list animals for adoption");
        if (org.getVerificationStatus() != VerificationStatus.VERIFIED) {
            throw ApiException.forbidden("Your organization must be verified by PawCare before listing animals");
        }
        AdoptionListing l = new AdoptionListing();
        l.setOrganizationId(org.getId());
        l.setOrganizationName(org.getName());
        apply(l, req);
        l.setStatus("AVAILABLE");
        return listings.save(l);
    }

    @PutMapping("/adoption/listings/{id}")
    @Transactional
    public AdoptionListing update(@PathVariable UUID id, @Valid @RequestBody AdoptionListingRequest req) {
        AdoptionListing l = listings.findById(id).orElseThrow(() -> ApiException.notFound("Listing"));
        orgAccess.requireMember(l.getOrganizationId());
        apply(l, req);
        return l;
    }

    @PutMapping("/adoption/listings/{id}/status")
    @Transactional
    public AdoptionListing listingStatus(@PathVariable UUID id, @RequestBody Map<String, String> body) {
        AdoptionListing l = listings.findById(id).orElseThrow(() -> ApiException.notFound("Listing"));
        orgAccess.requireMember(l.getOrganizationId());
        String s = body.get("status");
        if (!Set.of("AVAILABLE", "RESERVED", "ADOPTED", "WITHDRAWN").contains(s)) throw ApiException.badRequest("Invalid status");
        l.setStatus(s);
        return l;
    }

    private static void apply(AdoptionListing l, AdoptionListingRequest r) {
        l.setKind(r.kind());
        l.setName(r.name());
        l.setAnimalType(r.animalType());
        l.setBreed(r.breed());
        l.setAgeMonths(r.ageMonths());
        l.setGender(r.gender());
        l.setHealthStatus(r.healthStatus());
        l.setVaccinationDetails(r.vaccinationDetails());
        l.setRescueBackground(r.rescueBackground());
        l.setCity(r.city());
        l.setRequirements(r.requirements());
        l.setPhotoUrl(r.photoUrl());
    }

    // ---------- applications ----------
    @PostMapping("/adoption/applications")
    @ResponseStatus(HttpStatus.CREATED)
    public AdoptionApplication apply(@Valid @RequestBody ApplicationRequest req) {
        UUID uid = auth.userId();
        AdoptionListing l = listings.findById(req.listingId()).orElseThrow(() -> ApiException.notFound("Listing"));
        if (!"AVAILABLE".equals(l.getStatus())) throw ApiException.badRequest(l.getName() + " is not available right now");
        if (applications.existsByListingIdAndApplicantId(l.getId(), uid)) throw ApiException.conflict("You already applied");
        if (orgAccess.isMember(l.getOrganizationId())) throw ApiException.badRequest("You cannot apply to your own organization");
        AdoptionApplication a = new AdoptionApplication();
        a.setListingId(l.getId());
        a.setListingName(l.getName());
        a.setOrganizationId(l.getOrganizationId());
        a.setApplicantId(uid);
        a.setApplicantName(auth.name());
        a.setMessage(req.message());
        a.setHomeType(req.homeType());
        a.setHasOtherPets(req.hasOtherPets());
        a.setPhone(req.phone());
        a.setStatus("SUBMITTED");
        applications.save(a);
        notifications.notifyAll(members.findByOrganizationId(l.getOrganizationId()).stream().map(OrganizationMember::getUserId).toList(),
                "ADOPTION", "New " + l.getKind().toLowerCase() + " application", auth.name() + " applied for " + l.getName(), "/organization");
        notifications.notify(uid, "ADOPTION", "Application submitted", "Your application for " + l.getName() + " was sent to "
                + l.getOrganizationName() + ".", "/adoption/applications");
        return a;
    }

    @GetMapping("/adoption/applications")
    public List<AdoptionApplication> listApplications(@RequestParam(required = false) UUID organizationId) {
        if (organizationId != null) {
            orgAccess.requireMember(organizationId);
            return applications.findByOrganizationIdOrderByCreatedAtDesc(organizationId);
        }
        return applications.findByApplicantIdOrderByCreatedAtDesc(auth.userId());
    }

    @PutMapping("/adoption/applications/{id}")
    @Transactional
    public AdoptionApplication updateApplication(@PathVariable UUID id, @Valid @RequestBody ApplicationUpdate req) {
        AdoptionApplication a = applications.findById(id).orElseThrow(() -> ApiException.notFound("Application"));
        if (Set.of("COMPLETED", "REJECTED", "WITHDRAWN").contains(a.getStatus())) {
            throw ApiException.badRequest("Application is already " + a.getStatus());
        }
        if ("WITHDRAWN".equals(req.status())) {
            if (!a.getApplicantId().equals(auth.userId())) throw ApiException.forbidden("Only the applicant can withdraw");
            a.setStatus("WITHDRAWN");
            return a;
        }
        orgAccess.requireMember(a.getOrganizationId());
        if (!ORG_STATUSES.contains(req.status())) throw ApiException.badRequest("Invalid status");
        a.setStatus(req.status());
        a.setOrgNotes(req.notes());
        listings.findById(a.getListingId()).ifPresent(l -> {
            if ("APPROVED".equals(req.status())) l.setStatus("RESERVED");
            if ("COMPLETED".equals(req.status())) l.setStatus("ADOPTED");
        });
        audit.log("ADOPTION_APPLICATION_" + req.status(), "AdoptionApplication", id, null);
        notifications.notify(a.getApplicantId(), "ADOPTION", "Adoption application update",
                a.getListingName() + ": " + req.status().replace('_', ' ').toLowerCase()
                        + (req.notes() == null || req.notes().isBlank() ? "" : " - " + req.notes()), "/adoption/applications");
        return a;
    }

    // ---------- lost & found ----------
    @GetMapping("/lost-found")
    public List<LostFoundPost> lostFound(@RequestParam(required = false) String postType,
                                         @RequestParam(required = false) String animalType,
                                         @RequestParam(required = false) String city) {
        return lostFound.searchOpen(Strings.trimToNull(postType), Strings.trimToNull(animalType), Strings.like(city));
    }

    @PostMapping("/lost-found")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> createLostFound(@Valid @RequestBody LostFoundRequest req) {
        LostFoundPost p = new LostFoundPost();
        p.setUserId(auth.userId());
        p.setUserName(auth.name());
        p.setPostType(req.postType());
        p.setAnimalType(req.animalType());
        p.setPetName(req.petName());
        p.setDescription(req.description());
        p.setLastSeenLocation(req.lastSeenLocation());
        p.setCity(req.city());
        p.setSeenAt(req.seenAt());
        p.setContactPhone(req.contactPhone());
        p.setPhotoUrl(req.photoUrl());
        p.setStatus("OPEN");
        lostFound.save(p);
        // Nearby matching: opposite post type, same animal, same city.
        String opposite = "LOST".equals(req.postType()) ? "FOUND" : "LOST";
        var matches = lostFound.searchOpen(opposite, req.animalType(), Strings.like(req.city()));
        notifications.notifyAll(matches.stream().map(LostFoundPost::getUserId).filter(u -> !u.equals(p.getUserId())).toList(),
                "LOST_FOUND", "Possible match nearby", "A " + req.animalType().toLowerCase() + " was reported "
                        + req.postType().toLowerCase() + " in " + req.city(), "/lost-found");
        return Map.of("post", p, "possibleMatches", matches);
    }

    @PutMapping("/lost-found/{id}/resolve")
    @Transactional
    public LostFoundPost resolve(@PathVariable UUID id) {
        LostFoundPost p = lostFound.findById(id).orElseThrow(() -> ApiException.notFound("Post"));
        if (!p.getUserId().equals(auth.userId()) && !auth.isAdmin()) throw ApiException.forbidden("Not your post");
        p.setStatus("RESOLVED");
        return p;
    }
}
