package com.pawcare.assistant;

import com.pawcare.adoption.AdoptionController;
import com.pawcare.adoption.AdoptionListing;
import com.pawcare.adoption.AdoptionListingRepository;
import com.pawcare.assistant.QueryParser.Intent;
import com.pawcare.assistant.QueryParser.Parsed;
import com.pawcare.common.Enums.OrgType;
import com.pawcare.community.Community;
import com.pawcare.community.CommunityController;
import com.pawcare.disease.DiseaseAlert;
import com.pawcare.disease.DiseaseController;
import com.pawcare.disease.news.DiseaseNews;
import com.pawcare.disease.news.DiseaseNewsController;
import com.pawcare.disease.news.NewsMatcher;
import com.pawcare.doctor.Doctor;
import com.pawcare.doctor.DoctorController;
import com.pawcare.doctor.DoctorRepository;
import com.pawcare.knowledge.Article;
import com.pawcare.knowledge.ArticleController;
import com.pawcare.laboratory.DiagnosticTest;
import com.pawcare.laboratory.LaboratoryController;
import com.pawcare.marketplace.Listing;
import com.pawcare.marketplace.ListingRepository;
import com.pawcare.marketplace.MarketplaceController;
import com.pawcare.organization.Organization;
import com.pawcare.organization.OrganizationController;
import com.pawcare.organization.OrganizationRepository;
import com.pawcare.pharmacy.PharmacyController;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Stream;

/**
 * PawCare's built-in site assistant. It answers questions about what is listed on the site (pets, vets, clinics,
 * labs, medicines, alerts, articles, communities) by running the same public searches the pages use, so anything a
 * page hides (unverified vets, closed listings, unpublished alerts) stays hidden here too. Free: no external AI API.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AssistantService {
    public record Item(String title, String subtitle, String link, String badge) {}

    public record Link(String label, String to) {}

    /** reply: answer text; items: clickable results; links: section buttons; note: small disclaimer line. */
    public record Reply(String reply, List<Item> items, List<Link> links, List<String> suggestions, String note) {
        public Reply(String reply, List<Item> items, List<Link> links, List<String> suggestions) {
            this(reply, items, links, suggestions, null);
        }

        Reply withNote(String n) {
            return new Reply(reply, items, links, suggestions, n);
        }
    }

    static final int MAX_ITEMS = 5;
    static final List<String> STARTERS = List.of("Any dogs for adoption in Pune?", "Vets in Bengaluru",
            "24x7 emergency hospital", "Medicine for ticks", "Disease alerts in Karnataka", "How often should I deworm my puppy?");

    private final AdoptionController adoption;
    private final DoctorController doctors;
    private final OrganizationController organizations;
    private final LaboratoryController labs;
    private final PharmacyController pharmacy;
    private final MarketplaceController marketplace;
    private final DiseaseController disease;
    private final DiseaseNewsController news;
    private final ArticleController articles;
    private final CommunityController communities;
    private final OrganizationRepository orgRepo;
    private final DoctorRepository doctorRepo;
    private final AdoptionListingRepository adoptionRepo;
    private final ListingRepository listingRepo;

    private volatile Set<String> cityCache = Set.of();
    private volatile Instant cityCacheAt = Instant.EPOCH;

    public Reply answer(String message) {
        Parsed p = QueryParser.parse(message, knownCities());
        Reply r = switch (p.intent()) {
            case GREETING -> new Reply("Hi! I'm the PawCare assistant. Ask me about pets for adoption, vets, clinics, labs, "
                    + "medicines, disease alerts or pet-care tips, and I'll point you to the right page.", List.of(), List.of(), STARTERS);
            case THANKS -> new Reply("You're welcome! Anything else I can find for you?", List.of(), List.of(), STARTERS);
            case HELP, NONE -> p.intent() == Intent.NONE ? fallback(p) : help();
            case FAQ_BOOKING -> faq("To book a vet: open Find a Vet, choose a doctor, pick a free time slot and confirm. "
                    + "You need a free account and a pet added under My Pets. You can cancel or see bookings under Appointments.",
                    List.of(new Link("Find a Vet", "/doctors"), new Link("My appointments", "/appointments")));
            case FAQ_ACCOUNT -> faq("Create a free account with Sign up, then log in. Forgot your password? Use "
                    + "'Forgot password' on the login page. You can change your password or deactivate your account under Profile.",
                    List.of(new Link("Sign up", "/register"), new Link("Log in", "/login"), new Link("Profile", "/profile")));
            case FAQ_REPORT_DISEASE -> faq("To report a suspected disease case, log in and open Disease Alerts, then use "
                    + "'Report a case'. Our desk reviews every report before anything is published. For a sick animal, "
                    + "contact a vet straight away.", List.of(new Link("Disease Alerts", "/disease-alerts"), new Link("Find a Vet", "/doctors")));
            case FAQ_PROVIDER -> faq("Vets, clinics, labs, pharmacies, shelters and sellers can join for free: sign up, "
                    + "choose your role, and complete your profile. Profiles appear publicly after our team verifies them.",
                    List.of(new Link("Sign up", "/register"), new Link("Adopt & Foster", "/adoption"), new Link("Marketplace", "/marketplace")));
            default -> topic(p.intent(), p);
        };
        if (p.secondary() != null && !r.items().isEmpty()) {
            Link extra = sectionLink(p.secondary(), p);
            if (extra != null && r.links().stream().noneMatch(l -> l.to().equals(extra.to()))) {
                List<Link> links = new ArrayList<>(r.links());
                links.add(extra);
                r = new Reply(r.reply(), r.items(), links, r.suggestions(), r.note());
            }
        }
        return r;
    }

    // ------------------------------------------------------------------ topics

    private Reply topic(Intent intent, Parsed p) {
        try {
            return switch (intent) {
                case ADOPTION -> adoption(p);
                case SHELTER -> orgs(p, OrgType.WELFARE_HUB, "shelter or welfare organisation", "shelters and welfare organisations", "/adoption");
                case MARKETPLACE -> marketplace(p);
                case LOST_FOUND -> lostFound(p);
                case DOCTOR -> doctors(p);
                case HOSPITAL -> orgs(p, OrgType.HOSPITAL, "hospital or clinic", "hospitals and clinics", "/hospitals");
                case LAB -> labs(p);
                case PHARMACY -> medicines(p);
                case SERVICES -> orgs(p, OrgType.SERVICE_PROVIDER, "grooming or boarding service", "grooming and boarding services", "/services");
                case ALERTS -> alerts(p);
                case KNOWLEDGE -> knowledge(p, true);
                case COMMUNITY -> communities(p);
                default -> fallback(p);
            };
        } catch (RuntimeException e) {
            log.warn("Assistant search failed for intent {}: {}", intent, e.toString());
            return new Reply("Sorry, I couldn't search that just now. Please try again in a moment, or use the menu.",
                    List.of(), List.of(), STARTERS);
        }
    }

    private Reply adoption(Parsed p) {
        String kind = p.text().contains("foster") ? "FOSTER" : null;
        Function<String, List<AdoptionListing>> search = city -> adoption.search(kind, p.species(), city).stream()
                .filter(a -> p.city() != null || p.state() == null || p.state().equals(stateOf(a.getCity()))).toList();
        return located(p, search, a -> new Item(a.getName() + " - " + animal(a.getAnimalType(), a.getBreed()),
                        join(age(a.getAgeMonths()), a.getGender() == null ? null : cap(a.getGender()), a.getCity(), a.getOrganizationName()),
                        "/adoption?open=" + a.getId(), "FOSTER".equals(a.getKind()) ? "Foster" : "Adopt"),
                what(p, "pet", "FOSTER".equals(kind) ? "for fostering" : "for adoption"), "/adoption", "See all pets for adoption");
    }

    private Reply marketplace(Parsed p) {
        String q = p.species() == null ? first(p.keywords()) : null;
        BigDecimal max = p.maxPrice() == null ? null : BigDecimal.valueOf(p.maxPrice());
        Function<String, List<Listing>> search = city -> marketplace.search(p.species(), null, city, q, max).stream()
                .map(MarketplaceController.ListingView::listing)
                .filter(l -> p.city() != null || p.state() == null || p.state().equalsIgnoreCase(l.getState())).toList();
        return located(p, search, l -> new Item(l.getTitle(), join(animal(l.getAnimalType(), l.getBreed()), age(l.getAgeMonths()), l.getCity()),
                        "/marketplace", money(l.getPrice())),
                what(p, "listing", "for sale") + (max == null ? "" : " under " + money(max)), "/marketplace", "Open the Marketplace");
    }

    private Reply lostFound(Parsed p) {
        Function<String, List<com.pawcare.adoption.LostFoundPost>> search = city -> adoption.lostFound(p.postType(), p.species(), city)
                .stream().filter(l -> p.city() != null || p.state() == null || p.state().equals(stateOf(l.getCity()))).toList();
        String label = "LOST".equals(p.postType()) ? "lost-pet report" : "FOUND".equals(p.postType()) ? "found-pet report" : "lost & found post";
        Reply r = located(p, search, l -> new Item((l.getPetName() == null ? "" : l.getPetName() + " - ") + cap(l.getAnimalType()),
                        join(l.getLastSeenLocation(), l.getCity(), l.getSeenAt() == null ? null : "seen " + l.getSeenAt()),
                        "/lost-found", cap(l.getPostType())),
                label, "/lost-found", "Open Lost & Found");
        List<Link> links = new ArrayList<>(r.links());
        links.add(new Link("Report a lost or found pet", "/lost-found"));
        return new Reply(r.reply(), r.items(), links.stream().distinct().toList(), r.suggestions(), r.note());
    }

    static final Set<String> DOCTOR_WORDS = Set.of("vet", "vets", "veterinarian", "veterinarians", "veterinary", "doctor",
            "doctors", "specialist", "specialists", "consult", "consultation", "dermatologist", "surgeon", "skin", "surgery",
            "exotic", "vaccinate", "vaccination", "vaccine", "checkup", "check", "treatment", "treat", "call", "video", "clinic",
            "neuter", "spay", "sterilise", "sterilize", "dog", "dogs", "cat", "cats", "puppy", "kitten", "bird", "rabbit");

    private Reply doctors(Parsed p) {
        // "Dr Mehta" / "doctor Sana": look the name up first.
        List<String> names = p.keywords().stream().filter(w -> !DOCTOR_WORDS.contains(w) && !ANIMAL_WORDS.contains(w)).toList();
        boolean askedByName = QueryParser.has(p.text(), "dr") || QueryParser.has(p.text(), "doctor");
        if (!names.isEmpty() && askedByName) {
            var byName = doctors.search(p.city(), null, names.get(0), null, null, null, 0, 20).content().stream().map(c -> c.doctor()).toList();
            if (!byName.isEmpty()) {
                List<Item> items = byName.stream().map(d -> doctorItem(d, p.consultationType())).toList();
                return reply(items, count(items.size(), "vet") + " matching \"" + names.get(0) + "\":", new Link("See all vets", "/doctors"));
            }
            Reply all = doctorsBySpec(p);
            return new Reply("I couldn't find a vet named \"" + names.get(0) + "\" on PawCare. " + all.reply(), all.items(), all.links(),
                    all.suggestions(), all.note());
        }
        return doctorsBySpec(p);
    }

    private Item doctorItem(Doctor d, String consultationType) {
        return new Item(drName(d.getFullName()),
                join(d.getSpecialization(), d.getCity(), d.getExperienceYears() > 0 ? d.getExperienceYears() + " yrs exp" : null,
                        fee(d, consultationType)),
                "/doctors/" + d.getId(), rating(d.getRating(), d.getRatingCount()));
    }

    private Reply doctorsBySpec(Parsed p) {
        String spec = specialization(p);
        Function<String, List<Doctor>> search = city -> {
            var list = doctors.search(city, spec, null, p.consultationType(), null, null, 0, 50).content().stream()
                    .map(c -> c.doctor()).toList();
            if (list.isEmpty() && spec != null) {
                list = doctors.search(city, null, null, p.consultationType(), null, null, 0, 50).content().stream()
                        .map(c -> c.doctor()).toList();
            }
            return list.stream().filter(d -> p.city() != null || p.state() == null || p.state().equalsIgnoreCase(d.getState()))
                    .sorted(Comparator.comparing(Doctor::getRating, Comparator.nullsLast(Comparator.reverseOrder()))).toList();
        };
        String kind = "ONLINE".equals(p.consultationType()) ? "vet for online consultation"
                : "HOME_VISIT".equals(p.consultationType()) ? "vet for home visits"
                : "Vaccination".equals(spec) ? "vet for vaccination" : spec != null ? spec.toLowerCase(Locale.ROOT) + " vet" : "vet";
        return located(p, search, d -> doctorItem(d, p.consultationType()),
                kind, "/doctors", "See all vets");
    }

    private Reply orgs(Parsed p, OrgType type, String singular, String plural, String section) {
        boolean emergency = type == OrgType.HOSPITAL && p.emergency();
        boolean home = p.homeService();
        String q = type == OrgType.SERVICE_PROVIDER ? serviceWord(p) : null;
        Function<String, List<Organization>> search = city -> {
            var list = organizations.search(type, city, q, emergency, home, p.species(), 0, 50).content();
            if (list.isEmpty() && q != null) list = organizations.search(type, city, null, emergency, home, p.species(), 0, 50).content();
            return list.stream().filter(o -> p.city() != null || p.state() == null || p.state().equalsIgnoreCase(o.getState()))
                    .sorted(Comparator.comparing(Organization::getRating, Comparator.nullsLast(Comparator.reverseOrder()))).toList();
        };
        String what = singular + (emergency ? " with 24x7 emergency care" : "");
        Reply r = located(p, search, o -> new Item(o.getName(),
                        join(o.getCity(), o.getOpeningHours(), o.isHomeService() ? "home service" : null),
                        "/organizations/" + o.getId(), o.isEmergencyServices() ? "24x7" : rating(o.getRating(), o.getRatingCount())),
                what, section, "See all " + plural);
        if (emergency && !r.items().isEmpty()) {
            return r.withNote("In an emergency, call the clinic before you travel.");
        }
        return r;
    }

    private Reply labs(Parsed p) {
        List<Organization> found = new ArrayList<>(organizations.labs(p.city(), null, p.homeService()).content());
        boolean widened = false;
        if (found.isEmpty() && p.city() != null) {
            found = new ArrayList<>(organizations.labs(null, null, p.homeService()).content());
            widened = true;
        }
        found.removeIf(o -> p.city() == null && p.state() != null && !p.state().equalsIgnoreCase(o.getState()));
        List<String> words = p.keywords().stream().filter(w -> !Set.of("lab", "labs", "laboratory", "test", "tests",
                "diagnostic", "diagnostics", "report", "reports").contains(w)).toList();
        List<Item> items = new ArrayList<>();
        if (!words.isEmpty()) {
            for (Organization lab : found.stream().limit(10).toList()) {
                for (DiagnosticTest t : labs.listTests(lab.getId())) {
                    String hay = (t.getName() + " " + t.getCategory() + " " + Objects.toString(t.getDescription(), "")).toLowerCase(Locale.ROOT);
                    if (words.stream().anyMatch(hay::contains) && (!p.homeService() || t.isHomeCollection())) {
                        items.add(new Item(t.getName() + " - " + lab.getName(),
                                join(lab.getCity(), t.getSampleType(), t.getTurnaroundHours() + "h report", t.isHomeCollection() ? "home collection" : null),
                                "/labs?lab=" + lab.getId(), money(t.getPrice())));
                    }
                }
            }
        }
        String placeNote = widened ? "I couldn't find labs in " + p.city() + " yet, so here are labs in other cities." : null;
        if (!items.isEmpty()) {
            return reply(items, (placeNote == null ? "" : placeNote + " ") + "I found " + items.size() + (items.size() == 1 ? " matching test" : " matching tests") + found(p, !widened) + ":",
                    new Link("See all labs", "/labs"));
        }
        List<Item> labItems = found.stream().map(o -> new Item(o.getName(),
                join(o.getCity(), o.getOpeningHours(), o.isHomeService() ? "home sample collection" : null),
                "/labs?lab=" + o.getId(), rating(o.getRating(), o.getRatingCount()))).toList();
        if (labItems.isEmpty()) return none("lab", "/labs", "See all labs");
        return reply(labItems, (placeNote == null ? "" : placeNote + " ") + count(labItems.size(), "lab")
                + (widened ? "" : found(p, true)) + ". Open one to see its tests and prices:", new Link("See all labs", "/labs"));
    }

    private Reply medicines(Parsed p) {
        String category = medicineCategory(p.text());
        List<String> words = p.keywords().stream().filter(w -> !Set.of("medicine", "medicines", "tablet", "tablets", "pharmacy",
                "drug", "drugs", "syrup", "chemist", "buy", "order", "prescription").contains(w)).toList();
        var found = new LinkedHashSet<PharmacyController.MedicineView>();
        if (category != null) found.addAll(pharmacy.search(null, category, null));
        for (String w : words) if (found.size() < 20) found.addAll(pharmacy.search(null, null, w));
        if (found.isEmpty() && category == null && words.isEmpty()) found.addAll(pharmacy.search(null, null, null));
        List<PharmacyController.MedicineView> list = new ArrayList<>(found);
        // Prefer pharmacies in the asked city, but medicines are delivered, so show others when none are local.
        if (p.city() != null && list.stream().anyMatch(v -> cityMatches(v.pharmacyCity(), p.city()))) {
            list = list.stream().filter(v -> cityMatches(v.pharmacyCity(), p.city())).toList();
        }
        if (list.isEmpty()) {
            return none("medicine matching \"" + String.join(" ", words.isEmpty() ? List.of("that") : words) + "\"", "/pharmacy", "Browse the pharmacy");
        }
        List<Item> items = list.stream().map(v -> new Item(v.medicine().getName(),
                join(categoryLabel(v.medicine().getCategory()), v.pharmacyName(), v.pharmacyCity(),
                        v.medicine().isPrescriptionRequired() ? "prescription needed" : null),
                "/pharmacy?pharmacy=" + v.medicine().getPharmacyId(), money(v.medicine().getPrice()))).toList();
        return new Reply(count(items.size(), "medicine") + " in stock at PawCare pharmacies:", top(items),
                List.of(new Link("Open the pharmacy", "/pharmacy")), List.of())
                .withNote("Please follow your vet's advice on dose; some medicines need a prescription.");
    }

    private Reply alerts(Parsed p) {
        List<DiseaseAlert> list = disease.publicAlerts("active", p.state()).stream()
                .filter(a -> p.disease() == null || sameDisease(a.getDiseaseName(), p.disease()))
                .toList();
        List<Item> items = new ArrayList<>(list.stream().map(a -> new Item(a.getTitle(),
                join(a.getDiseaseName(), a.getRegionLabel() != null ? a.getRegionLabel() : join(a.getCity(), a.getState())),
                "/disease-alerts/" + a.getId(), cap(a.getSeverity()) + " - " + cap(a.getStatus()))).toList());
        List<DiseaseNews> headlines = news.list(p.state()).stream()
                .filter(n -> p.disease() == null || sameDisease(n.getDisease(), p.disease())).limit(3).toList();
        String place = p.state() == null ? "" : " in " + p.state();
        String subject = p.disease() == null ? "disease alerts" : p.disease() + " alerts";
        String reply;
        if (!items.isEmpty()) {
            reply = count(items.size(), "verified active alert") + (p.disease() == null ? "" : " for " + p.disease()) + place + ":";
        } else {
            reply = "There are no verified active " + subject + place + " right now.";
        }
        if (!headlines.isEmpty()) {
            reply += " " + headlines.size() + (headlines.size() == 1 ? " recent news report" : " recent news reports")
                    + " (not verified by PawCare) " + (headlines.size() == 1 ? "is" : "are") + " on the alerts page.";
            if (items.size() < MAX_ITEMS) {
                for (DiseaseNews n : headlines) {
                    if (items.size() >= MAX_ITEMS) break;
                    items.add(new Item(n.getTitle(), join(n.getPublisher(), n.getState(), "news - not verified"), "/disease-alerts", "News"));
                }
            }
        }
        return new Reply(reply, top(items), List.of(new Link("Open Disease Alerts", "/disease-alerts")),
                List.of("Vets near me", "How do I report a disease?"))
                .withNote(p.disease() != null ? "If your animal shows symptoms, keep it apart from others and contact a vet." : null);
    }

    private Reply knowledge(Parsed p, boolean primary) {
        List<Article> all = articles.list(null);
        List<String> words = p.keywords().stream().filter(w -> !ANIMAL_WORDS.contains(w) && !GENERIC_WORDS.contains(w)).toList();
        List<String> phrases = PHRASES.stream().filter(ph -> QueryParser.has(p.text(), ph)).toList();
        record Scored(Article a, int score) {}
        List<Scored> scored = all.stream().map(a -> new Scored(a, score(a, words, phrases, p.species())))
                .filter(s -> s.score() >= MIN_ARTICLE_SCORE)
                .sorted(Comparator.comparingInt(Scored::score).reversed()).limit(3).toList();
        if (scored.isEmpty()) {
            if (!primary) return null;
            return new Reply("I couldn't find a guide on that yet. Our knowledge centre has articles on vaccination, feeding, "
                    + "first aid, heat and monsoon care, allergies and adoption. For anything about your pet's health, please ask a vet.",
                    List.of(), medicineCategory(p.text()) != null
                            ? List.of(new Link("Knowledge centre", "/knowledge"), new Link("Find a Vet", "/doctors"), new Link("Pharmacy", "/pharmacy"))
                            : List.of(new Link("Knowledge centre", "/knowledge"), new Link("Find a Vet", "/doctors")), STARTERS);
        }
        Article best = scored.get(0).a();
        String summary = best.getSummary() == null || best.getSummary().isBlank() ? snippet(best.getBody()) : best.getSummary();
        List<Item> items = scored.stream().map(s -> new Item(s.a().getTitle(), cap(s.a().getCategory()),
                "/knowledge?article=" + s.a().getId(), "Guide")).toList();
        return new Reply("From our guide \"" + best.getTitle() + "\": " + summary, items,
                List.of(new Link("Knowledge centre", "/knowledge"), new Link("Ask a vet", "/doctors")), List.of())
                .withNote("General guidance only - for your pet's health, consult a vet.");
    }

    private Reply communities(Parsed p) {
        String q = first(p.keywords().stream().filter(w -> !Set.of("community", "communities", "group", "groups", "forum", "join",
                "discuss", "discussion").contains(w)).toList());
        List<Community> list = communities.list(q).stream().map(m -> (Community) m.get("community")).toList();
        if (list.isEmpty() && q != null) list = communities.list(null).stream().map(m -> (Community) m.get("community")).toList();
        if (p.species() != null) {
            String sp = p.species().toLowerCase(Locale.ROOT);
            var match = list.stream().filter(c -> (c.getName() + " " + c.getDescription()).toLowerCase(Locale.ROOT).contains(sp)).toList();
            if (!match.isEmpty()) list = match;
        }
        List<Item> items = list.stream().map(c -> new Item(c.getName(), snippet(c.getDescription()),
                "/community/" + c.getId(), c.getMemberCount() + " members")).toList();
        if (items.isEmpty()) return none("community", "/community", "Open Community");
        return reply(items, count(items.size(), "community") + " you can join:", new Link("Open Community", "/community"));
    }

    // ------------------------------------------------------------------ fallbacks

    private Reply help() {
        return new Reply("I can search PawCare for you. Try asking about: pets for adoption or sale, vets and clinics in your "
                + "city, 24x7 emergency hospitals, lab tests, medicines, grooming and boarding, lost & found pets, disease "
                + "alerts, communities, or pet-care tips.", List.of(), List.of(), STARTERS);
    }

    private Reply faq(String text, List<Link> links) {
        return new Reply(text, List.of(), links, List.of());
    }

    /** No clear intent: try articles, then a general name search across providers. */
    private Reply fallback(Parsed p) {
        if (!p.keywords().isEmpty()) {
            Reply k = knowledge(p, false);
            if (k != null) return k;
            String q = p.keywords().get(0);
            List<Item> items = new ArrayList<>();
            organizations.search(null, p.city(), q, false, false, null, 0, 5).content().forEach(o -> items.add(new Item(o.getName(),
                    join(cap(o.getType().name()), o.getCity()), "/organizations/" + o.getId(), null)));
            doctors.search(p.city(), null, q, null, null, null, 0, 5).content().forEach(c -> items.add(new Item(c.doctor().getFullName(),
                    join(c.doctor().getSpecialization(), c.doctor().getCity()), "/doctors/" + c.doctor().getId(), null)));
            if (!items.isEmpty()) return reply(items, "Here's what I found for \"" + q + "\":", null);
        }
        return new Reply("I'm not sure I understood. I can find pets for adoption, vets, clinics, labs, medicines, "
                + "grooming, lost & found pets, disease alerts and pet-care guides. Try one of these:", List.of(), List.of(), STARTERS);
    }

    // ------------------------------------------------------------------ helpers

    /** Searches in the asked city; if nothing is there, searches everywhere and says so. */
    private <T> Reply located(Parsed p, Function<String, List<T>> search, Function<T, Item> toItem, String what,
                              String section, String sectionLabel) {
        List<T> list = search.apply(p.city());
        if (list.isEmpty() && (p.city() != null || p.state() != null)) {
            list = search.apply(null);
            if (!list.isEmpty()) {
                List<Item> items = list.stream().map(toItem).toList();
                return reply(items, "I couldn't find any " + pluralize(what) + " in " + place(p)
                        + " right now. Here are some in other cities:", new Link(sectionLabel, section));
            }
        }
        if (list.isEmpty()) return none(what, section, sectionLabel);
        List<Item> items = list.stream().map(toItem).toList();
        return reply(items, count(items.size(), what) + found(p, true) + ":", new Link(sectionLabel, section));
    }

    private Reply reply(List<Item> items, String text, Link more) {
        String t = text;
        if (items.size() > MAX_ITEMS) t += " (showing the first " + MAX_ITEMS + ")";
        return new Reply(t, top(items), more == null ? List.of() : List.of(more), List.of());
    }

    private Reply none(String what, String section, String sectionLabel) {
        return new Reply("I couldn't find any " + what + " on PawCare right now. New listings are added often - "
                + "check the page below or try a different city.", List.of(), List.of(new Link(sectionLabel, section)), STARTERS);
    }

    private Link sectionLink(Intent intent, Parsed p) {
        return switch (intent) {
            case ADOPTION, SHELTER -> new Link("Adopt & Foster", "/adoption");
            case MARKETPLACE -> new Link("Marketplace", "/marketplace");
            case LOST_FOUND -> new Link("Lost & Found", "/lost-found");
            case DOCTOR -> new Link("Find a Vet", "/doctors");
            case HOSPITAL -> new Link("Hospitals & Clinics", "/hospitals");
            case LAB -> new Link("Labs & Diagnostics", "/labs");
            case PHARMACY -> new Link("Pharmacy", "/pharmacy");
            case SERVICES -> new Link("Grooming & Boarding", "/services");
            case ALERTS -> new Link("Disease Alerts", "/disease-alerts");
            case KNOWLEDGE -> new Link("Knowledge centre", "/knowledge");
            case COMMUNITY -> new Link("Community", "/community");
            default -> null;
        };
    }

    Set<String> knownCities() {
        if (Duration.between(cityCacheAt, Instant.now()).toMinutes() < 10 && !cityCache.isEmpty()) return cityCache;
        try {
            Set<String> s = new LinkedHashSet<>();
            Stream.of(orgRepo.distinctCities(), doctorRepo.distinctCities(), adoptionRepo.distinctCities(), listingRepo.distinctCities())
                    .flatMap(Collection::stream).filter(Objects::nonNull).map(String::trim).filter(c -> c.length() >= 3)
                    .sorted(Comparator.comparingInt(String::length).reversed()).forEach(s::add);
            cityCache = Set.copyOf(s);
            cityCacheAt = Instant.now();
        } catch (RuntimeException e) {
            log.warn("Could not load city list: {}", e.toString());
        }
        return cityCache;
    }

    private static boolean cityMatches(String a, String city) {
        return a != null && city != null && a.toLowerCase(Locale.ROOT).contains(city.toLowerCase(Locale.ROOT));
    }

    private static String stateOf(String city) {
        if (city == null) return null;
        String c = city.toLowerCase(Locale.ROOT).trim();
        if (c.equals("new delhi")) return "Delhi";
        String alias = QueryParser.CITY_ALIASES.get(c);
        return NewsMatcher.places().get(alias == null ? c : alias.toLowerCase(Locale.ROOT));
    }

    private static String place(Parsed p) {
        return p.city() != null ? p.city() : p.state();
    }

    private static String found(Parsed p, boolean withPlace) {
        return withPlace && (p.city() != null || p.state() != null) ? " in " + place(p) : "";
    }

    private static String what(Parsed p, String noun, String suffix) {
        String animal = p.species() == null ? noun : cap(p.species()).toLowerCase(Locale.ROOT).replace('_', ' ');
        return animal + " " + suffix;
    }

    /** "3 vets" / "1 vet" - pluralises the first word of the phrase that is a noun. */
    static String count(int n, String what) {
        if (n == 1) return "I found 1 " + what;
        String plural = pluralize(what);
        return "I found " + n + " " + plural;
    }

    static String pluralize(String phrase) {
        String[] parts = phrase.split(" ");
        int idx = 0;
        for (int i = 0; i < parts.length; i++) {
            if (Set.of("for", "in", "on", "you", "that", "with").contains(parts[i])) break;
            idx = i;
        }
        String w = parts[idx];
        String pl = w.endsWith("y") && !w.endsWith("ey") ? w.substring(0, w.length() - 1) + "ies"
                : w.endsWith("s") || w.endsWith("sh") || w.endsWith("ch") ? w + "es" : w + "s";
        if (w.equals("fish")) pl = "fish";
        if (w.equals("medicine")) pl = "medicines";
        parts[idx] = pl;
        return String.join(" ", parts);
    }

    private static List<Item> top(List<Item> items) {
        return items.size() > MAX_ITEMS ? items.subList(0, MAX_ITEMS) : items;
    }

    private static String first(List<String> words) {
        return words == null || words.isEmpty() ? null : words.get(0);
    }

    private static String specialization(Parsed p) {
        String t = p.text();
        if (QueryParser.has(t, "skin") || QueryParser.has(t, "derma") || QueryParser.has(t, "dermatologist")
                || QueryParser.has(t, "itching") || QueryParser.has(t, "allergy")) return "Dermatology";
        if (QueryParser.has(t, "surgery") || QueryParser.has(t, "surgeon") || QueryParser.has(t, "operation")) return "Surgery";
        if (QueryParser.has(t, "exotic") || "BIRD".equals(p.species()) || "RABBIT".equals(p.species())
                || "HAMSTER".equals(p.species()) || "GUINEA_PIG".equals(p.species())) return "Exotic";
        if (QueryParser.has(t, "vaccination") || QueryParser.has(t, "vaccine") || QueryParser.has(t, "vaccinate")) return "Vaccination";
        return null;
    }

    private static String serviceWord(Parsed p) {
        String t = p.text();
        if (QueryParser.has(t, "boarding") || QueryParser.has(t, "hostel") || QueryParser.has(t, "pet sitter")) return "board";
        if (QueryParser.has(t, "groom") || QueryParser.has(t, "grooming") || QueryParser.has(t, "spa")
                || QueryParser.has(t, "haircut") || QueryParser.has(t, "bath")) return "groom";
        if (QueryParser.has(t, "trainer") || QueryParser.has(t, "dog training")) return "train";
        if (QueryParser.has(t, "daycare") || QueryParser.has(t, "day care")) return "daycare";
        return null;
    }

    static String medicineCategory(String t) {
        if (QueryParser.has(t, "tick") || QueryParser.has(t, "flea") || QueryParser.has(t, "worm") || QueryParser.has(t, "deworm")
                || QueryParser.has(t, "deworming") || QueryParser.has(t, "dewormer") || QueryParser.has(t, "parasite")
                || QueryParser.has(t, "lice") || QueryParser.has(t, "mite")) return "ANTIPARASITIC";
        if (QueryParser.has(t, "pain") || QueryParser.has(t, "painkiller") || QueryParser.has(t, "arthritis")
                || QueryParser.has(t, "joint") || QueryParser.has(t, "fever")) return "PAIN_RELIEF";
        if (QueryParser.has(t, "eye") || QueryParser.has(t, "ear")) return "EYE_EAR";
        if (QueryParser.has(t, "vitamin") || QueryParser.has(t, "supplement") || QueryParser.has(t, "calcium")
                || QueryParser.has(t, "omega") || QueryParser.has(t, "multivitamin")) return "SUPPLEMENT";
        if (QueryParser.has(t, "stomach") || QueryParser.has(t, "digest") || QueryParser.has(t, "digestion")
                || QueryParser.has(t, "vomiting") || QueryParser.has(t, "diarrhea") || QueryParser.has(t, "diarrhoea")
                || QueryParser.has(t, "loose motion") || QueryParser.has(t, "probiotic")) return "DIGESTIVE";
        if (QueryParser.has(t, "antibiotic") || QueryParser.has(t, "infection") || QueryParser.has(t, "wound")) return "ANTIBIOTIC";
        return null;
    }

    private static boolean sameDisease(String a, String b) {
        if (a == null || b == null) return false;
        String x = a.toLowerCase(Locale.ROOT), y = b.toLowerCase(Locale.ROOT);
        String yHead = y.split("[ (]")[0];
        return x.contains(yHead) || y.contains(x.split("[ (]")[0]);
    }

    static final int MIN_ARTICLE_SCORE = 4;
    static final Set<String> ANIMAL_WORDS = Set.of("dog", "dogs", "puppy", "puppies", "pup", "cat", "cats", "kitten", "kittens",
            "bird", "birds", "rabbit", "rabbits", "parrot", "hamster", "fish", "cow", "goat", "horse", "doggo", "kitty", "bunny");
    static final Set<String> GENERIC_WORDS = Set.of("often", "much", "time", "times", "day", "days", "week", "month", "year",
            "old", "age", "care", "take", "keep", "make", "give", "start", "first", "best", "way", "ways", "tips", "guide");
    /** Multi-word topics matched as a whole (so "first aid" counts, but "first" alone does not). */
    static final List<String> PHRASES = List.of("first aid", "heat stroke", "hot weather", "vaccination schedule", "dog bite",
            "skin allergy", "new puppy", "monsoon");

    private static int score(Article a, List<String> words, List<String> phrases, String species) {
        String title = a.getTitle().toLowerCase(Locale.ROOT);
        String summary = Objects.toString(a.getSummary(), "").toLowerCase(Locale.ROOT);
        String body = Objects.toString(a.getBody(), "").toLowerCase(Locale.ROOT);
        String cat = Objects.toString(a.getCategory(), "").toLowerCase(Locale.ROOT).replace('_', ' ');
        int s = 0;
        for (String ph : phrases) {
            if (title.contains(ph) || cat.contains(ph)) s += 5;
            else if (summary.contains(ph) || body.contains(ph)) s += 3;
        }
        for (String w : words) {
            String stem = stem(w);
            if (stem.length() < 3) continue;
            if (title.contains(stem)) s += 4;
            if (cat.contains(stem)) s += 3;
            if (summary.contains(stem)) s += 2;
            if (body.contains(stem)) s += 1;
        }
        if (species != null && s > 0) {
            String sp = species.toLowerCase(Locale.ROOT);
            String other = sp.equals("dog") ? "cat" : sp.equals("cat") ? "dog" : null;
            if (title.contains(sp) || summary.contains(sp) || ("dog".equals(sp) && title.contains("pupp"))
                    || ("cat".equals(sp) && title.contains("kitten"))) s += 2;
            else if (other != null && title.contains(other)) s -= 2; // a dog guide is a poor answer about cats
        }
        return s;
    }

    /** Very light stemming so "vaccinate", "vaccination" and "vaccines" all match "vaccin". */
    static String stem(String w) {
        for (String suf : List.of("ations", "ation", "ating", "ates", "ate", "ings", "ing", "ies", "es", "ed", "s")) {
            if (w.length() - suf.length() >= 4 && w.endsWith(suf)) return w.substring(0, w.length() - suf.length());
        }
        return w;
    }

    private static String snippet(String s) {
        if (s == null) return null;
        String t = s.replaceAll("\\s+", " ").trim();
        if (t.length() <= 220) return t;
        int cut = t.lastIndexOf(". ", 220);
        return (cut > 80 ? t.substring(0, cut + 1) : t.substring(0, 217) + "...");
    }

    private static String animal(String type, String breed) {
        String a = cap(type);
        return breed == null || breed.isBlank() ? a : breed + " (" + a + ")";
    }

    private static String age(Integer months) {
        if (months == null) return null;
        if (months < 12) return months + (months == 1 ? " month" : " months");
        int y = months / 12;
        return y + (y == 1 ? " year" : " years");
    }

    private static String fee(Doctor d, String type) {
        BigDecimal f = "ONLINE".equals(type) ? d.getOnlineFee() : "HOME_VISIT".equals(type) ? d.getHomeVisitFee() : d.getClinicFee();
        return f == null || f.signum() <= 0 ? null : "fee " + money(f);
    }

    private static String rating(BigDecimal r, int count) {
        return r == null || count <= 0 || r.signum() <= 0 ? null : r.setScale(1, java.math.RoundingMode.HALF_UP) + " ★";
    }

    static String money(BigDecimal v) {
        if (v == null) return null;
        NumberFormat f = NumberFormat.getIntegerInstance(Locale.forLanguageTag("en-IN"));
        return "₹" + f.format(v.setScale(0, java.math.RoundingMode.HALF_UP));
    }

    private static String drName(String n) {
        if (n == null) return null;
        return n.toLowerCase(Locale.ROOT).startsWith("dr") ? n : "Dr. " + n;
    }

    private static String categoryLabel(String c) {
        if (c == null) return null;
        return switch (c) {
            case "EYE_EAR" -> "Eye & ear";
            case "PAIN_RELIEF" -> "Pain relief";
            default -> cap(c);
        };
    }

    static String cap(String s) {
        if (s == null || s.isBlank()) return null;
        String t = s.replace('_', ' ').toLowerCase(Locale.ROOT);
        return Character.toUpperCase(t.charAt(0)) + t.substring(1);
    }

    private static String join(String... parts) {
        StringBuilder b = new StringBuilder();
        for (String p : parts) {
            if (p == null || p.isBlank()) continue;
            if (!b.isEmpty()) b.append(" · ");
            b.append(p.trim());
        }
        return b.isEmpty() ? null : b.toString();
    }
}
