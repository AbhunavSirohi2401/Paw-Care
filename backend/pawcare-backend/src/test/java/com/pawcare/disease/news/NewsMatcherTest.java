package com.pawcare.disease.news;

import com.pawcare.disease.news.NewsMatcher.Disease;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class NewsMatcherTest {
    private static Disease disease(String name) {
        return NewsMatcher.DISEASES.stream().filter(d -> d.name().startsWith(name)).findFirst().orElseThrow();
    }

    @Test
    void detectsStatesAndCities() {
        assertThat(NewsMatcher.detectState("Telangana faces heightened bird flu outbreak risk")).isEqualTo("Telangana");
        assertThat(NewsMatcher.detectState("Bird flu confirmed in Alappuzha duck farms")).isEqualTo("Kerala");
        assertThat(NewsMatcher.detectState("Lumpy skin cases rise in Gurgaon villages")).isEqualTo("Haryana");
        assertThat(NewsMatcher.detectState("Outbreak in West Bengal poultry")).isEqualTo("West Bengal");
        assertThat(NewsMatcher.detectState("Bird flu: one more case confirmed on the Isle of Man")).isNull();
    }

    @Test
    void stateNamesMustBeWholeWords() {
        assertThat(NewsMatcher.detectState("Goal achieved: rabies drive")).isNull();
        assertThat(NewsMatcher.detectState("Rabies drive in Goa")).isEqualTo("Goa");
    }

    @Test
    void headlineMustNameTheDisease() {
        assertThat(NewsMatcher.mentions(disease("Avian"), "H5N1 detected in Ranchi poultry farm")).isTrue();
        assertThat(NewsMatcher.mentions(disease("Rabies"), "Rabid dog bites 12 in Lucknow")).isTrue();
        assertThat(NewsMatcher.mentions(disease("Rabies"), "Rabid fans flood Kolkata stadium")).isFalse();
        assertThat(NewsMatcher.mentions(disease("Canine Parvo"), "Parvo cases in Pune pets")).isTrue();
    }

    @Test
    void stripsPublisherAndBuildsStableKey() {
        String t = NewsMatcher.stripPublisher("Bird flu in Kerala - The Hindu", "The Hindu");
        assertThat(t).isEqualTo("Bird flu in Kerala");
        assertThat(NewsMatcher.titleKey("X", "Bird-flu in Kerala!")).isEqualTo(NewsMatcher.titleKey("X", "bird flu in  kerala"));
    }

    @Test
    void rejectsUnsafeUrls() {
        assertThat(NewsMatcher.isSafeUrl("https://news.example.com/a")).isTrue();
        assertThat(NewsMatcher.isSafeUrl("javascript:alert(1)")).isFalse();
        assertThat(NewsMatcher.isSafeUrl("ftp://x/y")).isFalse();
    }

    @Test
    void parsesRssAndBlocksDoctype() throws Exception {
        String rss = """
                <rss><channel><item><title>Bird flu in Kerala - The Hindu</title><link>https://n.example/1</link>
                <pubDate>Tue, 08 Dec 2026 01:04:00 GMT</pubDate><source url="https://thehindu.com">The Hindu</source></item></channel></rss>""";
        List<NewsFetcher.RawItem> items = NewsFetcher.parseRss(rss.getBytes(StandardCharsets.UTF_8), "GOOGLE_NEWS");
        assertThat(items).hasSize(1);
        assertThat(items.getFirst().publisher()).isEqualTo("The Hindu");

        String evil = "<?xml version=\"1.0\"?><!DOCTYPE x [<!ENTITY e SYSTEM \"file:///etc/passwd\">]><rss><item><title>&e;</title></item></rss>";
        org.assertj.core.api.Assertions.assertThatThrownBy(() -> NewsFetcher.parseRss(evil.getBytes(StandardCharsets.UTF_8), "X"))
                .isInstanceOf(Exception.class);
    }
}
