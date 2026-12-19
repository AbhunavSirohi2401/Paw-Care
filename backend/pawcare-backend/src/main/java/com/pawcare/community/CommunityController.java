package com.pawcare.community;

import com.pawcare.common.ApiException;
import com.pawcare.common.Enums.Role;
import com.pawcare.common.Enums.VerificationStatus;
import com.pawcare.common.Strings;
import com.pawcare.doctor.DoctorRepository;
import com.pawcare.security.AuthContext;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class CommunityController {
    public record CommunityRequest(@NotBlank @Size(max = 120) String name, @Size(max = 2000) String description,
                                   @Size(max = 40) String category, @Size(max = 500) String coverUrl) {}

    public record PostRequest(@NotBlank @Size(max = 5000) String content, @Size(max = 500) String imageUrl,
                              boolean educational) {}

    public record CommentRequest(@NotBlank @Size(max = 2000) String content) {}

    public record PostView(CommunityPost post, boolean liked, String communityName) {}

    private final CommunityRepository communities;
    private final CommunityMemberRepository members;
    private final CommunityPostRepository posts;
    private final PostCommentRepository comments;
    private final PostLikeRepository likes;
    private final DoctorRepository doctors;
    private final AuthContext auth;

    @GetMapping("/communities")
    public List<Map<String, Object>> list(@RequestParam(required = false) String q) {
        Set<UUID> joined = auth.userIdIfPresent().map(u -> members.findByUserId(u).stream()
                .map(CommunityMember::getCommunityId).collect(Collectors.toSet())).orElse(Set.of());
        return communities.search(Strings.like(q)).stream()
                .map(c -> Map.<String, Object>of("community", c, "joined", joined.contains(c.getId()))).toList();
    }

    @GetMapping("/communities/{id}")
    public Map<String, Object> get(@PathVariable UUID id) {
        Community c = communities.findById(id).orElseThrow(() -> ApiException.notFound("Community"));
        boolean joined = auth.userIdIfPresent().map(u -> members.existsByCommunityIdAndUserId(id, u)).orElse(false);
        return Map.of("community", c, "joined", joined);
    }

    @PostMapping("/communities")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public Community create(@Valid @RequestBody CommunityRequest req) {
        if (communities.existsByNameIgnoreCase(req.name().trim())) throw ApiException.conflict("A community with this name exists");
        Community c = new Community();
        c.setName(req.name().trim());
        c.setDescription(req.description());
        c.setCategory(req.category());
        c.setCoverUrl(req.coverUrl());
        c.setCreatedBy(auth.userId());
        c.setMemberCount(1);
        communities.save(c);
        CommunityMember m = new CommunityMember();
        m.setCommunityId(c.getId());
        m.setUserId(auth.userId());
        members.save(m);
        return c;
    }

    @PostMapping("/communities/{id}/join")
    @Transactional
    public Map<String, Boolean> join(@PathVariable UUID id) {
        UUID uid = auth.userId();
        Community c = communities.findById(id).orElseThrow(() -> ApiException.notFound("Community"));
        var existing = members.findByCommunityIdAndUserId(id, uid);
        if (existing.isPresent()) {
            members.delete(existing.get());
            c.setMemberCount(Math.max(0, c.getMemberCount() - 1));
            return Map.of("joined", false);
        }
        CommunityMember m = new CommunityMember();
        m.setCommunityId(id);
        m.setUserId(uid);
        members.save(m);
        c.setMemberCount(c.getMemberCount() + 1);
        return Map.of("joined", true);
    }

    @GetMapping("/communities/{id}/posts")
    public List<PostView> communityPosts(@PathVariable UUID id, @RequestParam(defaultValue = "0") int page) {
        Community c = communities.findById(id).orElseThrow(() -> ApiException.notFound("Community"));
        return views(posts.findByCommunityIdAndHiddenFalseOrderByCreatedAtDesc(id, PageRequest.of(page, 30)),
                Map.of(c.getId(), c.getName()));
    }

    @GetMapping("/posts/feed")
    public List<PostView> feed() {
        var ids = members.findByUserId(auth.userId()).stream().map(CommunityMember::getCommunityId).toList();
        var names = communities.findAllById(ids).stream().collect(Collectors.toMap(Community::getId, Community::getName));
        return views(posts.findByCommunityIdInAndHiddenFalseOrderByCreatedAtDesc(ids, PageRequest.of(0, 50)), names);
    }

    private List<PostView> views(List<CommunityPost> list, Map<UUID, String> names) {
        Set<UUID> liked = auth.userIdIfPresent().map(u -> likes.findByUserIdAndPostIdIn(u,
                list.stream().map(CommunityPost::getId).toList()).stream().map(PostLike::getPostId)
                .collect(Collectors.toSet())).orElse(Set.of());
        return list.stream().map(p -> new PostView(p, liked.contains(p.getId()), names.get(p.getCommunityId()))).toList();
    }

    @PostMapping("/communities/{id}/posts")
    @ResponseStatus(HttpStatus.CREATED)
    public CommunityPost createPost(@PathVariable UUID id, @Valid @RequestBody PostRequest req) {
        UUID uid = auth.userId();
        communities.findById(id).orElseThrow(() -> ApiException.notFound("Community"));
        if (!members.existsByCommunityIdAndUserId(id, uid)) throw ApiException.forbidden("Join the community to post");
        if (req.educational()) {
            boolean verifiedDoctor = doctors.findByUserId(uid)
                    .map(d -> d.getVerificationStatus() == VerificationStatus.VERIFIED).orElse(false);
            if (!verifiedDoctor && !auth.hasRole(Role.ORG_MANAGER) && !auth.isAdmin()) {
                throw ApiException.forbidden("Only verified veterinarians and organizations can publish educational posts");
            }
        }
        CommunityPost p = new CommunityPost();
        p.setCommunityId(id);
        p.setAuthorId(uid);
        p.setAuthorName(auth.name());
        p.setContent(req.content());
        p.setImageUrl(req.imageUrl());
        p.setEducational(req.educational());
        return posts.save(p);
    }

    @DeleteMapping("/posts/{postId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deletePost(@PathVariable UUID postId) {
        CommunityPost p = posts.findById(postId).orElseThrow(() -> ApiException.notFound("Post"));
        if (!p.getAuthorId().equals(auth.userId()) && !auth.isAdmin()) throw ApiException.forbidden("Not your post");
        posts.delete(p);
    }

    @PostMapping("/posts/{postId}/like")
    @Transactional
    public Map<String, Object> like(@PathVariable UUID postId) {
        UUID uid = auth.userId();
        CommunityPost p = posts.findById(postId).orElseThrow(() -> ApiException.notFound("Post"));
        var existing = likes.findByPostIdAndUserId(postId, uid);
        if (existing.isPresent()) {
            likes.delete(existing.get());
            p.setLikeCount(Math.max(0, p.getLikeCount() - 1));
            return Map.of("liked", false, "likeCount", p.getLikeCount());
        }
        PostLike l = new PostLike();
        l.setPostId(postId);
        l.setUserId(uid);
        likes.save(l);
        p.setLikeCount(p.getLikeCount() + 1);
        return Map.of("liked", true, "likeCount", p.getLikeCount());
    }

    @GetMapping("/posts/{postId}/comments")
    public List<PostComment> comments(@PathVariable UUID postId) {
        return comments.findByPostIdOrderByCreatedAtAsc(postId);
    }

    @PostMapping("/posts/{postId}/comments")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public PostComment comment(@PathVariable UUID postId, @Valid @RequestBody CommentRequest req) {
        CommunityPost p = posts.findById(postId).orElseThrow(() -> ApiException.notFound("Post"));
        PostComment c = new PostComment();
        c.setPostId(postId);
        c.setAuthorId(auth.userId());
        c.setAuthorName(auth.name());
        c.setContent(req.content());
        comments.save(c);
        p.setCommentCount(p.getCommentCount() + 1);
        return c;
    }

    @PostMapping("/posts/{postId}/report")
    @Transactional
    public Map<String, String> report(@PathVariable UUID postId) {
        auth.userId();
        CommunityPost p = posts.findById(postId).orElseThrow(() -> ApiException.notFound("Post"));
        p.setReportCount(p.getReportCount() + 1);
        if (p.getReportCount() >= 3) p.setHidden(true);
        return Map.of("message", "Thanks for reporting. A moderator will review this post.");
    }
}
