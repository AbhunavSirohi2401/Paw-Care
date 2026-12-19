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
@Table(name = "community_posts")
public class CommunityPost extends BaseEntity {
    private UUID communityId;
    private UUID authorId;
    private String authorName;
    private String content;
    private String imageUrl;
    /** Educational content may only be published by verified doctors, organizations or admins. */
    private boolean educational;
    private int likeCount;
    private int commentCount;
    private int reportCount;
    private boolean hidden;
}
