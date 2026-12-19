package com.pawcare.marketplace;

import com.pawcare.audit.AuditService;
import com.pawcare.common.ApiException;
import com.pawcare.common.Enums.Role;
import com.pawcare.common.Strings;
import com.pawcare.identity.UserRepository;
import com.pawcare.notification.NotificationService;
import com.pawcare.security.AuthContext;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Pet marketplace with moderation. Listings are reviewed by an admin before they are public.
 * The platform policy checks below are product safeguards, not a legal determination; the operator must
 * validate them against applicable animal-welfare and wildlife regulations.
 */
@RestController
@RequestMapping("/api/v1/marketplace")
@RequiredArgsConstructor
public class MarketplaceController {
    public record ListingRequest(@NotBlank @Size(max = 160) String title, @Size(max = 4000) String description,
                                 @NotBlank String animalType, @Size(max = 80) String breed,
                                 @Min(0) @Max(400) Integer ageMonths, String gender, @NotBlank @Size(max = 80) String city,
                                 @Size(max = 80) String state, @NotBlank @Size(max = 2000) String healthInfo,
                                 boolean vaccinated, @DecimalMin("0") BigDecimal price, @Size(max = 500) String photoUrl,
                                 @Size(max = 30) String contactPhone, boolean saveAsDraft) {}

    public record ReportRequest(@NotBlank @Size(max = 500) String reason) {}

    public record ListingView(Listing listing, boolean favorite) {}

    /** Species that may be listed. Everything else (wild / protected / exotic animals) is refused. */
    static final Set<String> ALLOWED_TYPES = Set.of("DOG", "CAT", "RABBIT", "FISH", "HAMSTER", "GUINEA_PIG", "BIRD");
    /** Keywords that indicate wild or protected species. Listings containing them are refused. */
    static final List<String> BLOCKED_KEYWORDS = List.of("monkey", "macaque", "langur", "star tortoise", "turtle", "tortoise",
            "parakeet", "ring-necked", "ringneck", "alexandrine", "munia", "myna", "mynah", "owl", "hornbill", "peacock",
            "peafowl", "pangolin", "mongoose", "snake", "python", "cobra", "lizard", "monitor lizard", "slow loris", "civet",
            "deer", "otter", "wild");
    static final int MIN_AGE_MONTHS_DOG_CAT = 2;

    private final ListingRepository listings;
    private final ListingReportRepository reports;
    private final ListingFavoriteRepository favorites;
    private final UserRepository users;
    private final NotificationService notifications;
    private final AuditService audit;
    private final AuthContext auth;

    @GetMapping("/listings")
    public List<ListingView> search(@RequestParam(required = false) String animalType,
                                    @RequestParam(required = false) String breed,
                                    @RequestParam(required = false) String city,
                                    @RequestParam(required = false) String q,
                                    @RequestParam(required = false) BigDecimal maxPrice) {
        var favs = auth.userIdIfPresent().map(u -> favorites.findByUserId(u).stream().map(ListingFavorite::getListingId)
                .collect(java.util.stream.Collectors.toSet())).orElse(Set.of());
        return listings.searchPublic(Strings.trimToNull(animalType), Strings.like(breed), Strings.like(city), Strings.like(q),
                maxPrice).stream().map(l -> new ListingView(l, favs.contains(l.getId()))).toList();
    }

    @GetMapping("/listings/{id}")
    public Listing get(@PathVariable UUID id) {
        Listing l = listings.findById(id).orElseThrow(() -> ApiException.notFound("Listing"));
        boolean seller = auth.userIdIfPresent().map(u -> u.equals(l.getSellerId())).orElse(false);
        if (!"APPROVED".equals(l.getStatus()) && !seller && !auth.isAdmin()) throw ApiException.notFound("Listing");
        return l;
    }

    @GetMapping("/listings/mine")
    public List<Listing> mine() {
        return listings.findBySellerIdOrderByCreatedAtDesc(auth.userId());
    }

    @PostMapping("/listings")
    @ResponseStatus(HttpStatus.CREATED)
    public Listing create(@Valid @RequestBody ListingRequest req) {
        auth.requireRole(Role.SELLER);
        Listing l = new Listing();
        l.setSellerId(auth.userId());
        l.setSellerName(auth.name());
        apply(l, req);
        l.setStatus(req.saveAsDraft() ? "DRAFT" : "PENDING_APPROVAL");
        listings.save(l);
        if (!req.saveAsDraft()) notifyModerators(l);
        return l;
    }

    @PutMapping("/listings/{id}")
    @Transactional
    public Listing update(@PathVariable UUID id, @Valid @RequestBody ListingRequest req) {
        Listing l = ownListing(id);
        if (Set.of("SOLD", "REHOMED", "SUSPENDED").contains(l.getStatus())) {
            throw ApiException.badRequest("This listing can no longer be edited");
        }
        apply(l, req);
        // Any edit goes back through moderation.
        l.setStatus(req.saveAsDraft() ? "DRAFT" : "PENDING_APPROVAL");
        if (!req.saveAsDraft()) notifyModerators(l);
        return l;
    }

    @PutMapping("/listings/{id}/status")
    @Transactional
    public Listing sellerStatus(@PathVariable UUID id, @RequestBody Map<String, String> body) {
        Listing l = ownListing(id);
        String s = body.get("status");
        if (!Set.of("SOLD", "REHOMED", "DRAFT").contains(s)) throw ApiException.badRequest("Invalid status");
        if ("SUSPENDED".equals(l.getStatus())) throw ApiException.badRequest("Suspended listings cannot be changed");
        l.setStatus(s);
        return l;
    }

    @PostMapping("/listings/{id}/report")
    @Transactional
    public Map<String, String> report(@PathVariable UUID id, @Valid @RequestBody ReportRequest req) {
        UUID uid = auth.userId();
        Listing l = listings.findById(id).orElseThrow(() -> ApiException.notFound("Listing"));
        if (reports.existsByListingIdAndReporterId(id, uid)) throw ApiException.conflict("You already reported this listing");
        ListingReport r = new ListingReport();
        r.setListingId(id);
        r.setReporterId(uid);
        r.setReason(req.reason());
        reports.save(r);
        l.setReportCount(l.getReportCount() + 1);
        if (l.getReportCount() >= 3 && "APPROVED".equals(l.getStatus())) {
            l.setStatus("SUSPENDED");
            l.setModerationNotes("Automatically suspended after multiple reports - pending admin review");
            audit.log("LISTING_AUTO_SUSPENDED", "Listing", id, "reports=" + l.getReportCount());
        }
        notifications.notifyAll(users.findIdsByRole(Role.ADMIN), "MODERATION", "Listing reported",
                l.getTitle() + ": " + req.reason(), "/admin");
        return Map.of("message", "Thanks. Our moderation team will review this listing.");
    }

    @PostMapping("/listings/{id}/favorite")
    public Map<String, Boolean> toggleFavorite(@PathVariable UUID id) {
        UUID uid = auth.userId();
        listings.findById(id).orElseThrow(() -> ApiException.notFound("Listing"));
        var existing = favorites.findByListingIdAndUserId(id, uid);
        if (existing.isPresent()) {
            favorites.delete(existing.get());
            return Map.of("favorite", false);
        }
        ListingFavorite f = new ListingFavorite();
        f.setListingId(id);
        f.setUserId(uid);
        favorites.save(f);
        return Map.of("favorite", true);
    }

    @GetMapping("/favorites")
    public List<Listing> myFavorites() {
        var ids = favorites.findByUserId(auth.userId()).stream().map(ListingFavorite::getListingId).toList();
        return listings.findByIdIn(ids).stream().filter(l -> "APPROVED".equals(l.getStatus())).toList();
    }

    private Listing ownListing(UUID id) {
        Listing l = listings.findById(id).orElseThrow(() -> ApiException.notFound("Listing"));
        if (!l.getSellerId().equals(auth.userId())) throw ApiException.notFound("Listing");
        return l;
    }

    private void notifyModerators(Listing l) {
        notifications.notifyAll(users.findIdsByRole(Role.ADMIN), "MODERATION", "Listing awaiting approval",
                l.getTitle() + " in " + l.getCity(), "/admin");
    }

    static void validatePolicy(ListingRequest r) {
        if (!ALLOWED_TYPES.contains(r.animalType())) {
            throw ApiException.badRequest("Listings for " + r.animalType()
                    + " are not permitted on PawCare. Consider adoption through a verified welfare hub.");
        }
        String text = (r.title() + " " + (r.description() == null ? "" : r.description()) + " "
                + (r.breed() == null ? "" : r.breed())).toLowerCase();
        for (String k : BLOCKED_KEYWORDS) {
            if (java.util.regex.Pattern.compile("\\b" + java.util.regex.Pattern.quote(k) + "\\b").matcher(text).find()) {
                throw ApiException.badRequest("This listing appears to involve a wild or protected species (\"" + k
                        + "\"), which cannot be listed.");
            }
        }
        if (Set.of("DOG", "CAT").contains(r.animalType()) && r.ageMonths() != null && r.ageMonths() < MIN_AGE_MONTHS_DOG_CAT) {
            throw ApiException.badRequest("Puppies and kittens must be at least " + MIN_AGE_MONTHS_DOG_CAT + " months old to be listed");
        }
    }

    private static void apply(Listing l, ListingRequest r) {
        validatePolicy(r);
        l.setTitle(r.title());
        l.setDescription(r.description());
        l.setAnimalType(r.animalType());
        l.setBreed(r.breed());
        l.setAgeMonths(r.ageMonths());
        l.setGender(r.gender());
        l.setCity(r.city());
        l.setState(r.state());
        l.setHealthInfo(r.healthInfo());
        l.setVaccinated(r.vaccinated());
        l.setPrice(r.price());
        l.setPhotoUrl(r.photoUrl());
        l.setContactPhone(r.contactPhone());
    }
}
