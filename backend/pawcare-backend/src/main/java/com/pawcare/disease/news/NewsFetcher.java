package com.pawcare.disease.news;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.ByteArrayInputStream;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/** Fetches headlines from public news search feeds. Only titles, links, publisher and date are kept. */
@Component
public class NewsFetcher {
    public record RawItem(String source, String title, String url, String publisher, Instant publishedAt) {}

    private static final String UA = "PawCareNewsBot/1.0 (+animal health awareness)";
    private static final DateTimeFormatter GDELT_DATE = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'");

    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();
    private final ObjectMapper json = new ObjectMapper();

    /** Google News RSS search, India edition, last 7 days. */
    public List<RawItem> googleNews(String query) throws Exception {
        String q = URLEncoder.encode("(" + query + ") India when:7d", StandardCharsets.UTF_8);
        byte[] body = get("https://news.google.com/rss/search?q=" + q + "&hl=en-IN&gl=IN&ceid=IN:en");
        return parseRss(body, "GOOGLE_NEWS");
    }

    /** GDELT DOC 2.0 full-text news search. GDELT asks for at most one request every 5 seconds. */
    public List<RawItem> gdelt(String query) throws Exception {
        String q = URLEncoder.encode("(" + query + ") India", StandardCharsets.UTF_8);
        byte[] body = get("https://api.gdeltproject.org/api/v2/doc/doc?query=" + q
                + "&mode=ArtList&format=json&maxrecords=75&timespan=7d&sort=DateDesc");
        List<RawItem> out = new ArrayList<>();
        JsonNode articles = json.readTree(body).path("articles");
        for (JsonNode a : articles) {
            Instant at;
            try {
                at = LocalDateTime.parse(a.path("seendate").asText(), GDELT_DATE).toInstant(ZoneOffset.UTC);
            } catch (Exception e) {
                continue;
            }
            out.add(new RawItem("GDELT", a.path("title").asText(), a.path("url").asText(), a.path("domain").asText(null), at));
        }
        return out;
    }

    private byte[] get(String url) throws Exception {
        HttpRequest req = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(25))
                .header("User-Agent", UA).GET().build();
        HttpResponse<byte[]> res = http.send(req, HttpResponse.BodyHandlers.ofByteArray());
        if (res.statusCode() != 200) throw new IllegalStateException("HTTP " + res.statusCode() + " from " + URI.create(url).getHost());
        return res.body();
    }

    static List<RawItem> parseRss(byte[] xml, String source) throws Exception {
        DocumentBuilderFactory f = DocumentBuilderFactory.newInstance();
        // no DTDs / external entities (XXE protection)
        f.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        f.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
        f.setExpandEntityReferences(false);
        NodeList items = f.newDocumentBuilder().parse(new ByteArrayInputStream(xml)).getElementsByTagName("item");
        List<RawItem> out = new ArrayList<>();
        for (int i = 0; i < items.getLength(); i++) {
            Element it = (Element) items.item(i);
            String title = text(it, "title");
            String link = text(it, "link");
            String publisher = text(it, "source");
            String date = text(it, "pubDate");
            if (title == null || link == null || date == null) continue;
            Instant at;
            try {
                at = ZonedDateTime.parse(date.trim(), DateTimeFormatter.RFC_1123_DATE_TIME).toInstant();
            } catch (Exception e) {
                continue;
            }
            out.add(new RawItem(source, title, link.trim(), publisher, at));
        }
        return out;
    }

    private static String text(Element parent, String tag) {
        NodeList n = parent.getElementsByTagName(tag);
        return n.getLength() == 0 ? null : n.item(0).getTextContent();
    }
}
