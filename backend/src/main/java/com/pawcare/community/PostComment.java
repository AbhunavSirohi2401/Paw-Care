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
@Table(name = "post_comments")
public class PostComment extends BaseEntity {
    private UUID postId;
    private UUID authorId;
    private String authorName;
    private String content;
}
