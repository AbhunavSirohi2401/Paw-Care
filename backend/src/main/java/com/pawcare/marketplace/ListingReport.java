package com.pawcare.marketplace;

import com.pawcare.common.BaseEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@Getter
@Setter
@Entity
@Table(name = "listing_reports")
public class ListingReport extends BaseEntity {
    private UUID listingId;
    private UUID reporterId;
    private String reason;
}
