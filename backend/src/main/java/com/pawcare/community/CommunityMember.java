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
@Table(name = "community_members")
public class CommunityMember extends BaseEntity {
    private UUID communityId;
    private UUID userId;
}
