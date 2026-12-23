package com.pawcare.assistant;

import com.pawcare.disease.news.NewsMatcher;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Rule-based understanding of a visitor's question: what they want (intent), where (city / state),
 * which animal, and the remaining search words. No external AI service is used, so it is free and fast.
 */
public final class QueryParser {
    private QueryParser() {}

    public enum Intent {
        GREETING, THANKS, HELP, FAQ_BOOKING, FAQ_ACCOUNT, FAQ_REPORT_DISEASE, FAQ_PROVIDER,
        ADOPTION, SHELTER, MARKETPLACE, LOST_FOUND, DOCTOR, HOSPITAL, LAB, PHARMACY, SERVICES,
        ALERTS, KNOWLEDGE, COMMUNITY, NONE
    }

    public record Parsed(String text, Intent intent, Intent secondary, String city, String state, String species,
                         String disease, List<String> keywords, boolean emergency, boolean homeService,
                         String consultationType, String postType, Integer maxPrice) {}

    private record Kw(String phrase, int weight) {}

    private static Kw kw(String phrase, int weight) { return new Kw(phrase, weight); }

    private static final Map<Intent, List<Kw>> KEYWORDS = new EnumMap<>(Intent.class);
    static {
        KEYWORDS.put(Intent.GREETING, List.of(kw("hi", 1), kw("hello", 1), kw("hey", 1), kw("namaste", 1),
                kw("good morning", 1), kw("good evening", 1), kw("good afternoon", 1)));
        KEYWORDS.put(Intent.THANKS, List.of(kw("thanks", 2), kw("thank you", 2), kw("thx", 2), kw("great", 1), kw("ok", 1)));
        KEYWORDS.put(Intent.HELP, List.of(kw("help", 2), kw("what can you do", 5), kw("what can i ask", 5),
                kw("what is pawcare", 5), kw("how does this work", 5), kw("how does pawcare work", 5), kw("who are you", 5)));
        KEYWORDS.put(Intent.FAQ_BOOKING, List.of(kw("book an appointment", 6), kw("book appointment", 6),
                kw("how do i book", 6), kw("how can i book", 6), kw("how to book", 6), kw("cancel appointment", 6),
                kw("cancel my appointment", 6), kw("reschedule", 5)));
        KEYWORDS.put(Intent.FAQ_ACCOUNT, List.of(kw("sign up", 6), kw("signup", 6), kw("create account", 6),
                kw("create an account", 6), kw("register", 4), kw("login", 5), kw("log in", 5), kw("sign in", 5),
                kw("forgot password", 6), kw("reset password", 6), kw("change password", 6), kw("delete my account", 6),
                kw("deactivate", 5)));
        KEYWORDS.put(Intent.FAQ_REPORT_DISEASE, List.of(kw("report a disease", 7), kw("report disease", 7),
                kw("report a case", 7), kw("report an outbreak", 7), kw("report outbreak", 7), kw("report a sick", 7)));
        KEYWORDS.put(Intent.FAQ_PROVIDER, List.of(kw("list my clinic", 7), kw("register my clinic", 7),
                kw("add my clinic", 7), kw("list my hospital", 7), kw("register my hospital", 7), kw("list my lab", 7),
                kw("list my pharmacy", 7), kw("join as a vet", 7), kw("join as vet", 7), kw("i am a vet", 7),
                kw("i am a doctor", 7), kw("list my pet", 7), kw("sell my pet", 7), kw("post a listing", 7),
                kw("put up for adoption", 7), kw("list for adoption", 7), kw("become a seller", 7), kw("onboard", 4),
                kw("sell my", 7), kw("rehome my", 7)));
        KEYWORDS.put(Intent.ADOPTION, List.of(kw("adopt", 4), kw("adoption", 4), kw("adopting", 4), kw("foster", 4),
                kw("rehome", 3), kw("available", 1), kw("rescue", 2), kw("rescued", 2), kw("free pet", 3), kw("give away", 3)));
        KEYWORDS.put(Intent.SHELTER, List.of(kw("shelter", 4), kw("ngo", 4), kw("welfare", 4), kw("animal welfare", 5),
                kw("rescue centre", 5), kw("rescue center", 5), kw("volunteer", 3), kw("donate", 3)));
        KEYWORDS.put(Intent.MARKETPLACE, List.of(kw("buy", 3), kw("purchase", 3), kw("for sale", 4), kw("sale", 2),
                kw("sell", 2), kw("marketplace", 5), kw("breeder", 3), kw("price", 2), kw("cost", 1), kw("cheap", 2)));
        KEYWORDS.put(Intent.LOST_FOUND, List.of(kw("lost", 4), kw("missing", 4), kw("found a", 4), kw("found dog", 4),
                kw("found cat", 4), kw("ran away", 4), kw("runaway", 4), kw("stray found", 4)));
        KEYWORDS.put(Intent.DOCTOR, List.of(kw("vet", 4), kw("veterinarian", 4), kw("veterinary", 3), kw("doctor", 4),
                kw("dr", 2), kw("specialist", 3), kw("dermatologist", 4), kw("surgeon", 4), kw("consult", 3),
                kw("consultation", 3), kw("home visit", 3), kw("online consultation", 4), kw("video call", 3), kw("checkup", 2),
                kw("check up", 2), kw("vaccinate", 3), kw("treat", 2), kw("treatment", 3), kw("neuter", 4), kw("spay", 4),
                kw("sterilise", 4), kw("sterilize", 4), kw("sterilisation", 4), kw("sterilization", 4)));
        KEYWORDS.put(Intent.HOSPITAL, List.of(kw("hospital", 4), kw("clinic", 4), kw("emergency", 4), kw("24x7", 3),
                kw("24/7", 3), kw("icu", 3), kw("open now", 2), kw("night", 1)));
        KEYWORDS.put(Intent.LAB, List.of(kw("lab", 4), kw("laboratory", 4), kw("diagnostic", 4), kw("test", 3),
                kw("blood test", 5), kw("x-ray", 4), kw("xray", 4), kw("ultrasound", 4), kw("pathology", 4), kw("cbc", 4),
                kw("sample collection", 4), kw("lab report", 4)));
        KEYWORDS.put(Intent.PHARMACY, List.of(kw("medicine", 4), kw("tablet", 4), kw("syrup", 4), kw("drug", 3),
                kw("pharmacy", 5), kw("chemist", 4), kw("dewormer", 4), kw("deworming", 3), kw("tick", 3), kw("flea", 3),
                kw("antibiotic", 4), kw("supplement", 3), kw("vitamin", 3), kw("ointment", 4), kw("drops", 3),
                kw("prescription", 3), kw("painkiller", 4)));
        KEYWORDS.put(Intent.SERVICES, List.of(kw("groom", 4), kw("grooming", 4), kw("boarding", 4), kw("daycare", 4),
                kw("day care", 4), kw("trainer", 4), kw("dog training", 4), kw("walker", 4), kw("dog walking", 4),
                kw("spa", 3), kw("bath", 2), kw("haircut", 3), kw("pet sitter", 4), kw("hostel", 3)));
        KEYWORDS.put(Intent.ALERTS, List.of(kw("disease", 3), kw("outbreak", 5), kw("alert", 4), kw("epidemic", 5),
                kw("spreading", 3), kw("news", 2), kw("infection", 1), kw("virus", 2)));
        KEYWORDS.put(Intent.KNOWLEDGE, List.of(kw("how", 1), kw("why", 1), kw("what should", 2), kw("should i", 2),
                kw("tips", 3), kw("guide", 3), kw("advice", 3), kw("care", 1), kw("feed", 3), kw("feeding", 3), kw("diet", 3),
                kw("food", 1), kw("vaccination schedule", 5), kw("vaccine schedule", 5), kw("vaccination", 2), kw("vaccine", 2),
                kw("first aid", 5), kw("bite", 3), kw("bitten", 3), kw("heat", 2), kw("summer", 3), kw("hot weather", 4),
                kw("monsoon", 3), kw("rain", 2), kw("allergy", 3), kw("itching", 3), kw("scratching", 3), kw("training", 2),
                kw("behaviour", 3), kw("behavior", 3), kw("potty", 3), kw("toilet", 2), kw("checklist", 3),
                kw("symptom", 2), kw("vomit", 3), kw("vomiting", 3), kw("diarrhea", 3), kw("diarrhoea", 3),
                kw("not eating", 3), kw("sick", 2), kw("safe to eat", 4), kw("can dogs eat", 5), kw("can cats eat", 5),
                kw("new puppy", 3), kw("first time owner", 4)));
        KEYWORDS.put(Intent.COMMUNITY, List.of(kw("community", 5), kw("group", 3), kw("forum", 4), kw("discuss", 3),
                kw("discussion", 3), kw("join", 2), kw("meet other", 4), kw("pet parents", 3), kw("chat with", 2)));
    }

    private static final Map<String, String> SPECIES = new LinkedHashMap<>();
    static {
        String[][] s = {{"guinea pig", "GUINEA_PIG"}, {"puppy", "DOG"}, {"puppies", "DOG"}, {"pup", "DOG"}, {"dog", "DOG"},
                {"doggo", "DOG"}, {"kitten", "CAT"}, {"kitty", "CAT"}, {"cat", "CAT"}, {"parrot", "BIRD"},
                {"budgie", "BIRD"}, {"cockatiel", "BIRD"}, {"lovebird", "BIRD"}, {"bird", "BIRD"}, {"bunny", "RABBIT"},
                {"rabbit", "RABBIT"}, {"hamster", "HAMSTER"}, {"fish", "FISH"}, {"goldfish", "FISH"}, {"cow", "COW"},
                {"cattle", "COW"}, {"buffalo", "COW"}, {"goat", "GOAT"}, {"horse", "HORSE"}, {"turtle", "TURTLE"}};
        for (String[] p : s) SPECIES.put(p[0], p[1]);
    }

    /** Spellings people type that differ from the city names stored in listings. */
    static final Map<String, String> CITY_ALIASES = Map.ofEntries(
            Map.entry("bangalore", "Bengaluru"), Map.entry("bengaluru", "Bengaluru"), Map.entry("bombay", "Mumbai"),
            Map.entry("gurgaon", "Gurugram"), Map.entry("calcutta", "Kolkata"), Map.entry("madras", "Chennai"),
            Map.entry("poona", "Pune"), Map.entry("trivandrum", "Thiruvananthapuram"), Map.entry("mysore", "Mysuru"),
            Map.entry("vizag", "Visakhapatnam"), Map.entry("new delhi", "Delhi"), Map.entry("ncr", "Delhi"),
            Map.entry("cochin", "Kochi"), Map.entry("baroda", "Vadodara"), Map.entry("benaras", "Varanasi"));

    private static final Set<String> STOPWORDS = Set.of("a", "an", "the", "is", "are", "am", "was", "were", "be", "any",
            "anything", "some", "i", "me", "my", "mine", "we", "our", "you", "your", "it", "its", "this", "that", "there",
            "here", "in", "on", "at", "for", "of", "to", "from", "with", "near", "nearby", "around", "by", "and", "or",
            "do", "does", "did", "can", "could", "would", "will", "shall", "should", "please", "pls", "plz", "show",
            "find", "list", "tell", "give", "get", "need", "want", "looking", "look", "search", "where", "what", "which",
            "who", "when", "how", "why", "have", "has", "had", "available", "best", "good", "top", "nearest", "know",
            "about", "info", "information", "details", "all", "also", "something", "someone", "pet", "pets", "animal",
            "animals", "city", "area", "today", "now", "under", "below", "less", "than", "rs", "inr", "rupees", "me?",
            "india", "new", "like", "into", "very", "much", "many", "more", "other", "others", "if", "so", "not", "no",
            "yes", "ok", "okay", "hi", "hello", "hey", "thanks", "thank", "help", "home", "visit", "online", "open");

    private static final Map<String, Pattern> PATTERNS = new ConcurrentHashMap<>();

    /** Whole-word, optionally plural, case-insensitive match on already-lowercased text. */
    static boolean has(String text, String phrase) {
        return PATTERNS.computeIfAbsent(phrase, p -> Pattern.compile(
                "(?<![a-z0-9])" + Pattern.quote(p) + "(?:s|es)?(?![a-z0-9])")).matcher(text).find();
    }

    private static final Pattern PRICE = Pattern.compile(
            "(?:under|below|less than|within|upto|up to|max|budget)\\s*(?:rs\\.?|inr|₹)?\\s*([0-9][0-9,]{0,8})\\s*(k)?(?![a-z0-9])");

    public static Parsed parse(String raw, Collection<String> knownCities) {
        String text = normalize(raw);

        Map<Intent, Integer> scores = new EnumMap<>(Intent.class);
        KEYWORDS.forEach((intent, list) -> {
            int s = 0;
            for (Kw k : list) if (has(text, k.phrase())) s += k.weight();
            if (s > 0) scores.put(intent, s);
        });

        String species = null;
        for (var e : SPECIES.entrySet()) if (has(text, e.getKey())) { species = e.getValue(); break; }

        String disease = null;
        for (var d : NewsMatcher.DISEASES) {
            if (d.keywords().stream().anyMatch(k -> has(text, k))) { disease = d.name(); break; }
        }
        if (disease != null) scores.merge(Intent.ALERTS, 3, Integer::sum);

        // location
        String city = null, state = null;
        for (var e : CITY_ALIASES.entrySet()) if (has(text, e.getKey())) { city = e.getValue(); break; }
        if (city == null && knownCities != null) {
            for (String c : knownCities) {
                if (c != null && !c.isBlank() && has(text, c.toLowerCase(Locale.ROOT))) { city = c.trim(); break; }
            }
        }
        for (var e : NewsMatcher.places().entrySet()) {
            if (!has(text, e.getKey())) continue;
            boolean isState = e.getKey().equalsIgnoreCase(e.getValue()) || e.getKey().equals("orissa");
            if (isState) {
                if (state == null) state = e.getValue();
            } else if (city == null) {
                city = capitalize(e.getKey());
                state = e.getValue();
            }
        }
        if (city != null && state == null) state = NewsMatcher.places().get(city.toLowerCase(Locale.ROOT));
        if ("Delhi".equals(city)) state = "Delhi";
        // City-states: the state name is also the city people search for.
        if (city == null && state != null && Set.of("Delhi", "Chandigarh", "Puducherry").contains(state)) city = state;

        boolean emergency = has(text, "emergency") || has(text, "24x7") || has(text, "24/7") || has(text, "urgent")
                || has(text, "night");
        boolean homeService = has(text, "home visit") || has(text, "at home") || has(text, "home collection")
                || has(text, "home sample") || has(text, "doorstep");
        String consultationType = has(text, "online") || has(text, "video") ? "ONLINE"
                : has(text, "home visit") || has(text, "at home") ? "HOME_VISIT" : null;
        String postType = has(text, "found a") || has(text, "found dog") || has(text, "found cat") || has(text, "stray found")
                ? "FOUND" : has(text, "lost") || has(text, "missing") || has(text, "ran away") ? "LOST" : null;

        Integer maxPrice = null;
        Matcher m = PRICE.matcher(text);
        if (m.find()) {
            try {
                int v = Integer.parseInt(m.group(1).replace(",", ""));
                int price = m.group(2) != null ? v * 1000 : v;
                if (price >= 100) maxPrice = price; // "under 2 years" is an age, not a price
            } catch (NumberFormatException ignored) { /* not a price */ }
        }

        // A bare animal ("any dogs in Pune?") most often means pets available for adoption.
        if (species != null && scores.keySet().stream().noneMatch(QueryParser::isTopic)) {
            scores.merge(Intent.ADOPTION, 2, Integer::sum);
        }
        // Greetings / thanks only count when nothing else was asked.
        if (scores.keySet().stream().anyMatch(i -> i != Intent.GREETING && i != Intent.THANKS && i != Intent.KNOWLEDGE)) {
            scores.remove(Intent.GREETING);
            scores.remove(Intent.THANKS);
        }
        // "Where can I ..." / a place name points at a directory section rather than an article.
        if ((city != null || has(text, "where") || has(text, "near") || has(text, "nearby"))
                && scores.keySet().stream().anyMatch(QueryParser::isDirectory)) {
            scores.computeIfPresent(Intent.KNOWLEDGE, (k, v) -> Math.max(0, v - 2));
        }
        scores.values().removeIf(v -> v <= 0);

        List<Map.Entry<Intent, Integer>> ranked = new ArrayList<>(scores.entrySet());
        ranked.sort(Map.Entry.<Intent, Integer>comparingByValue(Comparator.reverseOrder())
                .thenComparing(e -> e.getKey().ordinal()));
        Intent intent = ranked.isEmpty() ? Intent.NONE : ranked.get(0).getKey();
        Intent secondary = ranked.size() > 1 && ranked.get(1).getValue() >= 3 && isTopic(ranked.get(1).getKey())
                && isTopic(intent) ? ranked.get(1).getKey() : null;

        return new Parsed(text, intent, secondary, city, state, species, disease, keywords(text, city, state),
                emergency, homeService, consultationType, postType, maxPrice);
    }

    static boolean isTopic(Intent i) {
        return i.ordinal() >= Intent.ADOPTION.ordinal() && i != Intent.NONE;
    }

    static boolean isDirectory(Intent i) {
        return Set.of(Intent.ADOPTION, Intent.SHELTER, Intent.MARKETPLACE, Intent.LOST_FOUND, Intent.DOCTOR,
                Intent.HOSPITAL, Intent.LAB, Intent.PHARMACY, Intent.SERVICES).contains(i);
    }

    static String normalize(String raw) {
        if (raw == null) return "";
        String t = raw.toLowerCase(Locale.ROOT).replace('’', '\'');
        t = t.replaceAll("[^a-z0-9₹/,.'\\- ]", " ").replaceAll("\\s+", " ").trim();
        return t;
    }

    /** Words left after removing filler, places and animal names - used for free-text matching. */
    static List<String> keywords(String text, String city, String state) {
        Set<String> drop = new LinkedHashSet<>(STOPWORDS);
        if (city != null) drop.addAll(List.of(city.toLowerCase(Locale.ROOT).split(" ")));
        if (state != null) drop.addAll(List.of(state.toLowerCase(Locale.ROOT).split(" ")));
        CITY_ALIASES.keySet().forEach(a -> drop.addAll(List.of(a.split(" "))));
        List<String> out = new ArrayList<>();
        for (String w : text.split("[\\s,./?!]+")) {
            String x = w.replaceAll("^['\\-]+|['\\-]+$", "");
            if (x.endsWith("'s")) x = x.substring(0, x.length() - 2);
            if (x.length() < 3 || drop.contains(x) || x.chars().allMatch(Character::isDigit)) continue;
            if (!out.contains(x)) out.add(x);
        }
        return out.size() > 8 ? out.subList(0, 8) : out;
    }

    private static String capitalize(String s) {
        StringBuilder b = new StringBuilder();
        for (String w : s.split(" ")) {
            if (!b.isEmpty()) b.append(' ');
            b.append(Character.toUpperCase(w.charAt(0))).append(w.substring(1));
        }
        return b.toString();
    }
}
