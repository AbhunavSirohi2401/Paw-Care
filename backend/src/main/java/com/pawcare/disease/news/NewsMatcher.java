package com.pawcare.disease.news;

import java.net.URI;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Pure matching rules for the news feed: which diseases to search for, how to recognise an Indian state in a
 * headline, and how to normalise titles for de-duplication. Matching uses the headline only.
 */
public final class NewsMatcher {
    private NewsMatcher() {}

    public record Disease(String name, List<String> species, List<String> keywords, String query) {}

    public static final List<Disease> DISEASES = List.of(
            new Disease("Avian Influenza (bird flu)", List.of("BIRD"),
                    List.of("bird flu", "avian influenza", "avian flu", "h5n1"), "\"bird flu\" OR \"avian influenza\" OR H5N1"),
            new Disease("Lumpy Skin Disease", List.of("COW", "GOAT"), List.of("lumpy skin"), "\"lumpy skin\""),
            new Disease("Swine Fever (incl. African swine fever)", List.of("OTHER"), List.of("african swine fever", "swine fever"), "\"swine fever\""),
            new Disease("Foot-and-Mouth Disease", List.of("COW", "GOAT"),
                    List.of("foot and mouth disease", "foot-and-mouth", "foot & mouth"), "\"foot and mouth disease\" OR \"foot-and-mouth\""),
            new Disease("Rabies", List.of("DOG", "CAT"), List.of("rabies", "rabid dog", "rabid dogs", "rabid stray"), "rabies OR \"rabid dog\""),
            new Disease("Canine Parvovirus", List.of("DOG"), List.of("parvovirus", "parvo virus", "parvo"), "parvovirus OR \"parvo virus\" dogs"),
            new Disease("Canine Distemper", List.of("DOG"), List.of("distemper"), "distemper dogs"),
            new Disease("Anthrax", List.of("COW", "GOAT"), List.of("anthrax"), "anthrax cattle OR anthrax animals"),
            new Disease("Glanders", List.of("HORSE"), List.of("glanders"), "glanders")
    );

    /** Place name -> canonical state / UT name (the same spelling users pick in their profile). Longest names first. */
    static final Map<String, String> PLACES = new LinkedHashMap<>();
    static {
        String[][] places = {
                {"andaman and nicobar", "Andaman and Nicobar Islands"}, {"jammu and kashmir", "Jammu and Kashmir"},
                {"dadra and nagar haveli", "Dadra and Nagar Haveli and Daman and Diu"}, {"arunachal pradesh", "Arunachal Pradesh"},
                {"himachal pradesh", "Himachal Pradesh"}, {"madhya pradesh", "Madhya Pradesh"}, {"andhra pradesh", "Andhra Pradesh"},
                {"uttar pradesh", "Uttar Pradesh"}, {"west bengal", "West Bengal"}, {"tamil nadu", "Tamil Nadu"},
                {"uttarakhand", "Uttarakhand"}, {"chhattisgarh", "Chhattisgarh"}, {"maharashtra", "Maharashtra"},
                {"karnataka", "Karnataka"}, {"telangana", "Telangana"}, {"rajasthan", "Rajasthan"}, {"jharkhand", "Jharkhand"},
                {"meghalaya", "Meghalaya"}, {"nagaland", "Nagaland"}, {"mizoram", "Mizoram"}, {"manipur", "Manipur"},
                {"tripura", "Tripura"}, {"haryana", "Haryana"}, {"gujarat", "Gujarat"}, {"kerala", "Kerala"},
                {"odisha", "Odisha"}, {"orissa", "Odisha"}, {"punjab", "Punjab"}, {"bihar", "Bihar"}, {"assam", "Assam"},
                {"sikkim", "Sikkim"}, {"goa", "Goa"}, {"ladakh", "Ladakh"}, {"puducherry", "Puducherry"},
                {"lakshadweep", "Lakshadweep"}, {"chandigarh", "Chandigarh"}, {"delhi", "Delhi"},
                // major cities / districts frequently used in headlines
                {"thiruvananthapuram", "Kerala"}, {"visakhapatnam", "Andhra Pradesh"}, {"bhubaneswar", "Odisha"},
                {"bengaluru", "Karnataka"}, {"bangalore", "Karnataka"}, {"hyderabad", "Telangana"}, {"ahmedabad", "Gujarat"},
                {"alappuzha", "Kerala"}, {"kottayam", "Kerala"}, {"kozhikode", "Kerala"}, {"thrissur", "Kerala"},
                {"kochi", "Kerala"}, {"mumbai", "Maharashtra"}, {"nagpur", "Maharashtra"}, {"pune", "Maharashtra"},
                {"chennai", "Tamil Nadu"}, {"coimbatore", "Tamil Nadu"}, {"madurai", "Tamil Nadu"}, {"kolkata", "West Bengal"},
                {"lucknow", "Uttar Pradesh"}, {"kanpur", "Uttar Pradesh"}, {"noida", "Uttar Pradesh"}, {"varanasi", "Uttar Pradesh"},
                {"gurugram", "Haryana"}, {"gurgaon", "Haryana"}, {"jaipur", "Rajasthan"}, {"jodhpur", "Rajasthan"},
                {"bhopal", "Madhya Pradesh"}, {"indore", "Madhya Pradesh"}, {"patna", "Bihar"}, {"ranchi", "Jharkhand"},
                {"raipur", "Chhattisgarh"}, {"guwahati", "Assam"}, {"dehradun", "Uttarakhand"}, {"shimla", "Himachal Pradesh"},
                {"srinagar", "Jammu and Kashmir"}, {"mysuru", "Karnataka"}, {"surat", "Gujarat"}, {"vadodara", "Gujarat"},
                {"ludhiana", "Punjab"}, {"amritsar", "Punjab"}, {"vijayawada", "Andhra Pradesh"}, {"imphal", "Manipur"},
        };
        for (String[] p : places) PLACES.put(p[0], p[1]);
    }

    /** Lower-case place name (state or major city) to canonical state name. */
    public static Map<String, String> places() {
        return java.util.Collections.unmodifiableMap(PLACES);
    }

    private static final Map<String, Pattern> PATTERNS = new java.util.concurrent.ConcurrentHashMap<>();

    private static Pattern word(String phrase) {
        return PATTERNS.computeIfAbsent(phrase, k -> Pattern.compile("(?<![a-z])" + Pattern.quote(k) + "(?![a-z])"));
    }

    /** True if the headline itself names the disease (search engines also match on article body text). */
    public static boolean mentions(Disease d, String title) {
        String t = title.toLowerCase(Locale.ROOT);
        return d.keywords().stream().anyMatch(k -> word(k).matcher(t).find());
    }

    /** First Indian state / UT (or major city mapped to its state) named in the headline, else null. */
    public static String detectState(String title) {
        String t = title.toLowerCase(Locale.ROOT);
        for (Map.Entry<String, String> e : PLACES.entrySet()) {
            if (word(e.getKey()).matcher(t).find()) return e.getValue();
        }
        return null;
    }

    /** Google News titles end with " - Publisher"; drop that suffix. */
    public static String stripPublisher(String title, String publisher) {
        String t = title.trim();
        if (publisher != null && !publisher.isBlank() && t.endsWith(" - " + publisher.trim())) {
            t = t.substring(0, t.length() - publisher.trim().length() - 3).trim();
        }
        return t;
    }

    /** Key used to skip the same headline arriving from several feeds. */
    public static String titleKey(String disease, String title) {
        String norm = title.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9 ]", " ").replaceAll("\\s+", " ").trim();
        String key = disease + "|" + norm;
        return key.length() > 300 ? key.substring(0, 300) : key;
    }

    /** Only plain http(s) links are stored, so nothing like javascript: can reach the UI. */
    public static boolean isSafeUrl(String url) {
        if (url == null || url.length() > 1000) return false;
        try {
            URI u = URI.create(url.trim());
            return ("https".equalsIgnoreCase(u.getScheme()) || "http".equalsIgnoreCase(u.getScheme())) && u.getHost() != null;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }
}
