package com.pawcare.disease.news;

import com.pawcare.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** A news article that mentions an animal disease and an Indian state. Not verified by PawCare. */
@Getter
@Setter
@Entity
@Table(name = "disease_news")
public class DiseaseNews extends BaseEntity {
    /** GOOGLE_NEWS or GDELT */
    private String source;
    private String title;
    private String url;
    private String publisher;
    private Instant publishedAt;
    private String disease;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(columnDefinition = "text[]")
    private List<String> species = new ArrayList<>();

    private String state;
    @com.fasterxml.jackson.annotation.JsonIgnore
    private String titleKey;
    /** NEW, DISMISSED, PROMOTED */
    private String status = "NEW";
    private UUID alertId;
    @com.fasterxml.jackson.annotation.JsonIgnore
    private boolean notified;
}
