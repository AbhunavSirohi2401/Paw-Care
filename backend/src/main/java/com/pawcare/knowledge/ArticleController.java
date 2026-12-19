package com.pawcare.knowledge;

import com.pawcare.common.ApiException;
import com.pawcare.common.Enums.VerificationStatus;
import com.pawcare.common.Strings;
import com.pawcare.doctor.DoctorRepository;
import com.pawcare.security.AuthContext;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/** Veterinary Knowledge Centre: reviewed articles by verified vets / admins. */
@RestController
@RequestMapping("/api/v1/articles")
@RequiredArgsConstructor
public class ArticleController {
    public record ArticleRequest(@NotBlank @Size(max = 200) String title, @NotBlank String category,
                                 @Size(max = 1000) String summary, @NotBlank @Size(max = 20000) String body) {}

    private final ArticleRepository articles;
    private final DoctorRepository doctors;
    private final AuthContext auth;

    @GetMapping
    public List<Article> list(@RequestParam(required = false) String category) {
        return Strings.isBlank(category) ? articles.findByReviewedTrueOrderByCreatedAtDesc()
                : articles.findByReviewedTrueAndCategoryOrderByCreatedAtDesc(category);
    }

    @GetMapping("/{id}")
    public Article get(@PathVariable UUID id) {
        return articles.findById(id).filter(Article::isReviewed).orElseThrow(() -> ApiException.notFound("Article"));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Article create(@Valid @RequestBody ArticleRequest req) {
        var doctor = doctors.findByUserId(auth.userId()).filter(d -> d.getVerificationStatus() == VerificationStatus.VERIFIED);
        if (doctor.isEmpty() && !auth.isAdmin()) throw ApiException.forbidden("Only verified veterinarians can publish articles");
        Article a = new Article();
        a.setTitle(req.title());
        a.setCategory(req.category());
        a.setSummary(req.summary());
        a.setBody(req.body());
        a.setAuthorName(doctor.map(d -> "Dr. " + d.getFullName()).orElse("PawCare Editorial Team"));
        a.setReviewed(true);
        return articles.save(a);
    }
}
