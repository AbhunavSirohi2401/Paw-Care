package com.pawcare.community;

import com.pawcare.common.BaseEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@Getter
@Setter
@Entity
@Table(name = "communities")
public class Community extends BaseEntity {
    private String name;
    private String description;
    private String category;
    private String coverUrl;
    private UUID createdBy;
    private int memberCount;
}
