package com.pawcare.knowledge;

import com.pawcare.common.BaseEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "articles")
public class Article extends BaseEntity {
    private String title;
    private String category;
    private String summary;
    private String body;
    private String authorName;
    private boolean reviewed = true;
}
