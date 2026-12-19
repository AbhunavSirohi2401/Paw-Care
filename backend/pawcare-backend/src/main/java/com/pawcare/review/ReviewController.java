package com.pawcare.review;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class ReviewController {
    private final ReviewRepository reviews;

    @GetMapping("/doctors/{id}/reviews")
    public List<Review> doctorReviews(@PathVariable UUID id) {
        return reviews.findTop50ByTargetTypeAndTargetIdOrderByCreatedAtDesc("DOCTOR", id);
    }
}
