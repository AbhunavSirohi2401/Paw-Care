package com.pawcare.marketplace;

import com.pawcare.common.ApiException;
import com.pawcare.marketplace.MarketplaceController.ListingRequest;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MarketplacePolicyTest {

    private static ListingRequest req(String type, String title, String description, Integer ageMonths) {
        return new ListingRequest(title, description, type, null, ageMonths, "MALE", "Pune", "Maharashtra",
                "Healthy, vet checked", true, BigDecimal.valueOf(5000), null, null, false);
    }

    @Test
    void allowsNormalDogListing() {
        assertThatCode(() -> MarketplaceController.validatePolicy(req("DOG", "Labrador puppy", "Playful", 3)))
                .doesNotThrowAnyException();
    }

    @Test
    void rejectsDisallowedSpecies() {
        assertThatThrownBy(() -> MarketplaceController.validatePolicy(req("HORSE", "Pony", null, 24)))
                .isInstanceOf(ApiException.class).hasMessageContaining("not permitted");
    }

    @Test
    void rejectsProtectedSpeciesKeywordEvenAcrossLines() {
        assertThatThrownBy(() -> MarketplaceController.validatePolicy(
                req("BIRD", "Talking bird", "Very friendly\nalso selling a star tortoise", 12)))
                .isInstanceOf(ApiException.class).hasMessageContaining("star tortoise");
    }

    @Test
    void keywordMatchIsWholeWord() {
        assertThatCode(() -> MarketplaceController.validatePolicy(req("CAT", "Persian cat", "Comes with a baby monitor", 4)))
                .doesNotThrowAnyException();
    }

    @Test
    void rejectsUnderagePuppy() {
        assertThatThrownBy(() -> MarketplaceController.validatePolicy(req("DOG", "Beagle puppy", null, 1)))
                .isInstanceOf(ApiException.class).hasMessageContaining("at least 2 months");
    }
}
