package com.pawcare.notification;

import com.pawcare.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@Getter
@Setter
@Entity
@Table(name = "notifications")
public class Notification extends BaseEntity {
    private UUID userId;
    private String type;
    private String title;
    private String message;
    private String link;
    @Column(name = "is_read")
    private boolean read;
}
