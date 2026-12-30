package com.expansion.server.domain.gallery.service;

import com.expansion.server.domain.challenge.service.ChallengeEntryService;
import com.expansion.server.domain.common.entity.Like;
import com.expansion.server.domain.common.entity.Tag;
import com.expansion.server.domain.common.repository.CategoryRepository;
import com.expansion.server.domain.common.repository.LikeRepository;
import com.expansion.server.domain.common.repository.TagRepository;
import com.expansion.server.domain.gallery.dto.*;
import com.expansion.server.domain.gallery.entity.*;
import com.expansion.server.domain.gallery.repository.*;
import com.expansion.server.domain.notification.entity.NotificationType;
import com.expansion.server.domain.notification.event.NotificationEvent;
import com.expansion.server.domain.user.entity.Profile;
import com.expansion.server.domain.user.entity.User;
import com.expansion.server.domain.user.service.EmailVerificationGuard;
import com.expansion.server.domain.user.repository.ProfileRepository;
import com.expansion.server.domain.user.repository.UserRepository;
import com.expansion.server.global.exception.CustomException;
import com.expansion.server.global.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import tools.jackson.databind.ObjectMapper;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class GalleryService {

    private final GalleryPostRepository galleryPostRepository;
    private final GalleryImageRepository galleryImageRepository;
    private final GalleryCommentRepository galleryCommentRepository;
    private final PostTagRepository postTagRepository;
    private final TagRepository tagRepository;
    private final LikeRepository likeRepository;
    private final CategoryRepository categoryRepository;
    private final UserRepository userRepository;
    private final ProfileRepository profileRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final ObjectMapper objectMapper;
    private final ChallengeEntryService challengeEntryService;

    private static final String TARGET_TYPE = "GALLERY_POST";

    // ──────────────────────────────────────────────
    // 게시물 CRUD
    // ──────────────────────────────────────────────

    @Transactional
    public GalleryPostResponse createPost(Long userId, GalleryPostCreateRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new CustomException(ErrorCode.USER_NOT_FOUND));
        EmailVerificationGuard.assertVerified(user);   // 소프트 게이트 — 미인증 시 작품 등록 불가

        GalleryPost originPost = null;
        if (request.getOriginPostId() != null) {
            originPost = galleryPostRepository.findById(request.getOriginPostId())
                    .orElseThrow(() -> new CustomException(ErrorCode.POST_NOT_FOUND));
            originPost.incrementRemixCount();
        }

        var category = request.getCategoryId() != null
                ? categoryRepository.findById(request.getCategoryId()).orElse(null)
                : null;

        GalleryType galleryType = GalleryType.valueOf(request.getGalleryType());
        boolean isDedicated = galleryType == GalleryType.DEDICATED;

        GalleryPost post = GalleryPost.builder()
                .user(user)
                .category(category)
                .title(request.getTitle())
                .description(request.getDescription())
                .thumbnailUrl(request.getThumbnailUrl())
                .galleryType(galleryType)
                .visibility(request.getVisibility() != null
                        ? Visibility.valueOf(request.getVisibility()) : Visibility.PUBLIC)
                .isEditable(request.isEditable())
                .isCollaborative(request.isCollaborative())
                .originPost(originPost)
                // .ppit 전용 필드는 DEDICATED만 저장 (FREE는 전부 null 계약)
                .paletteData(isDedicated ? toJson(request.getPalette()) : null)
                .fileUrl(isDedicated ? request.getFileUrl() : null)
                .canvasWidth(isDedicated ? request.getCanvasWidth() : null)
                .canvasHeight(isDedicated ? request.getCanvasHeight() : null)
                .dedicatedVisibility(isDedicated ? toJson(request.getDedicatedVisibility()) : null)
                .build();

        galleryPostRepository.save(post);

        // 이미지 저장
        saveImages(post, request.getImageUrls());

        // 태그 저장
        List<String> tags = saveTags(post, request.getTags());

        Profile profile = profileRepository.findByUser_UserId(userId).orElse(null);
        List<String> imageUrls = request.getImageUrls() != null ? request.getImageUrls() : List.of();

        // 작성자 본인이므로 마스킹 없음 (currentUserId = userId)
        GalleryPostResponse response = buildResponse(post, profile, imageUrls, tags, false, userId);

        // 챌린지 참가 체크 — 실패해도 예외 없이 결과만 돌려받으므로 작품 등록은 그대로 커밋된다
        if (Boolean.TRUE.equals(request.getChallengeEntry())) {
            response = response.toBuilder()
                    .challengeEntryResult(challengeEntryService.enter(userId, post).name())
                    .build();
        }
        return response;
    }

    public GalleryPostResponse getPost(Long postId, Long currentUserId) {
        GalleryPost post = galleryPostRepository.findById(postId)
                .orElseThrow(() -> new CustomException(ErrorCode.POST_NOT_FOUND));

        // 비공개 게시물 접근 제한
        requireViewable(post, currentUserId);

        Profile profile = profileRepository.findByUser_UserId(post.getUser().getUserId()).orElse(null);

        List<String> imageUrls = galleryImageRepository
                .findByPost_PostIdOrderBySortOrderAsc(postId)
                .stream()
                .map(GalleryImage::getImageUrl)
                .toList();

        List<String> tags = postTagRepository.findByPost_PostId(postId)
                .stream()
                .map(pt -> pt.getTag().getTagName())
                .toList();

        boolean isLiked = currentUserId != null
                && likeRepository.existsByUser_UserIdAndTargetIdAndTargetType(
                currentUserId, postId, TARGET_TYPE);

        return buildResponse(post, profile, imageUrls, tags, isLiked, currentUserId);
    }

    /** 조회수만 증가 — POST /view 전용. 데이터 조회 없이 단순 카운트 증가만 수행 */
    @Transactional
    public void incrementView(Long postId, Long currentUserId) {
        GalleryPost post = galleryPostRepository.findById(postId)
                .orElseThrow(() -> new CustomException(ErrorCode.POST_NOT_FOUND));
        requireViewable(post, currentUserId);   // 상세와 같은 규칙 — 비공개 작품 조회수를 남이 올리지 못하게
        post.incrementViewCount();
    }

    @Transactional
    public GalleryPostResponse getPostAndIncrementView(Long postId, Long currentUserId) {
        GalleryPost post = galleryPostRepository.findById(postId)
                .orElseThrow(() -> new CustomException(ErrorCode.POST_NOT_FOUND));

        requireViewable(post, currentUserId);

        post.incrementViewCount();

        Profile profile = profileRepository.findByUser_UserId(post.getUser().getUserId()).orElse(null);

        List<String> imageUrls = galleryImageRepository
                .findByPost_PostIdOrderBySortOrderAsc(postId)
                .stream()
                .map(GalleryImage::getImageUrl)
                .toList();

        List<String> tags = postTagRepository.findByPost_PostId(postId)
                .stream()
                .map(pt -> pt.getTag().getTagName())
                .toList();

        boolean isLiked = currentUserId != null
                && likeRepository.existsByUser_UserIdAndTargetIdAndTargetType(
                currentUserId, postId, TARGET_TYPE);

        return buildResponse(post, profile, imageUrls, tags, isLiked, currentUserId);
    }

    @Transactional
    public GalleryPostResponse updatePost(Long userId, Long postId, GalleryPostUpdateRequest request) {
        GalleryPost post = galleryPostRepository.findById(postId)
                .orElseThrow(() -> new CustomException(ErrorCode.POST_NOT_FOUND));

        if (!post.getUser().getUserId().equals(userId)) {
            throw new CustomException(ErrorCode.ACCESS_DENIED);
        }

        var category = request.getCategoryId() != null
                ? categoryRepository.findById(request.getCategoryId()).orElse(null)
                : post.getCategory();

        Visibility visibility = request.getVisibility() != null
                ? Visibility.valueOf(request.getVisibility()) : null;

        boolean isEditable = request.getIsEditable() != null ? request.getIsEditable() : post.isEditable();

        post.update(request.getTitle(), request.getDescription(),
                request.getThumbnailUrl(), visibility, isEditable, category);

        // 전용 갤러리(.ppit) 메타/팔레트/공개토글 갱신 — DEDICATED만 (FREE는 전부 null 계약)
        if (post.getGalleryType() == GalleryType.DEDICATED) {
            post.updateDedicated(toJson(request.getPalette()), request.getFileUrl(),
                    request.getCanvasWidth(), request.getCanvasHeight(),
                    toJson(request.getDedicatedVisibility()));
        }

        // 이미지 교체
        if (request.getImageUrls() != null) {
            galleryImageRepository.deleteByPost_PostId(postId);
            saveImages(post, request.getImageUrls());
        }

        // 태그 교체
        List<String> tags;
        if (request.getTags() != null) {
            // 기존 태그 카운트 감소
            postTagRepository.findByPost_PostId(postId).forEach(pt -> pt.getTag().decreasePostCount());
            postTagRepository.deleteByPost_PostId(postId);
            tags = saveTags(post, request.getTags());
        } else {
            tags = postTagRepository.findByPost_PostId(postId)
                    .stream().map(pt -> pt.getTag().getTagName()).toList();
        }

        Profile profile = profileRepository.findByUser_UserId(userId).orElse(null);
        List<String> imageUrls = galleryImageRepository
                .findByPost_PostIdOrderBySortOrderAsc(postId)
                .stream().map(GalleryImage::getImageUrl).toList();

        boolean isLiked = likeRepository.existsByUser_UserIdAndTargetIdAndTargetType(
                userId, postId, TARGET_TYPE);

        // 작성자 본인만 수정 가능하므로 마스킹 없음 (currentUserId = userId)
        return buildResponse(post, profile, imageUrls, tags, isLiked, userId);
    }

    @Transactional
    public void deletePost(Long userId, Long postId) {
        GalleryPost post = galleryPostRepository.findById(postId)
                .orElseThrow(() -> new CustomException(ErrorCode.POST_NOT_FOUND));

        if (!post.getUser().getUserId().equals(userId)) {
            throw new CustomException(ErrorCode.ACCESS_DENIED);
        }

        // 태그 카운트 감소 (PostTag는 cascade로 삭제되므로 카운트만 먼저 처리)
        postTagRepository.findByPost_PostId(postId)
                .forEach(pt -> pt.getTag().decreasePostCount());

        // 댓글은 cascade 설정이 없으므로 FK 위반 방지를 위해 먼저 삭제
        galleryCommentRepository.deleteByPost_PostId(postId);

        galleryPostRepository.delete(post);
    }

    // ──────────────────────────────────────────────
    // 목록 조회
    // ──────────────────────────────────────────────

    public Page<GalleryPostSummary> getPostList(String galleryType, Pageable pageable) {
        GalleryType type = GalleryType.valueOf(galleryType);
        Page<GalleryPost> posts = galleryPostRepository
                .findByVisibilityAndGalleryType(Visibility.PUBLIC, type, pageable);

        return toSummaryPage(posts);
    }

    public Page<GalleryPostSummary> getUserPosts(Long targetUserId, Long currentUserId, Pageable pageable) {
        Page<GalleryPost> posts;
        if (targetUserId.equals(currentUserId)) {
            posts = galleryPostRepository.findByUser_UserId(targetUserId, pageable);
        } else {
            posts = galleryPostRepository.findByUser_UserIdAndVisibility(
                    targetUserId, Visibility.PUBLIC, pageable);
        }
        return toSummaryPage(posts);
    }

    public Page<GalleryPostSummary> searchPosts(String keyword, Pageable pageable) {
        return toSummaryPage(galleryPostRepository.searchByKeyword(keyword, pageable));
    }

    public Page<GalleryPostSummary> getPostsByTag(String tagName, String type, Pageable pageable) {
        GalleryType galleryType = (type != null) ? GalleryType.valueOf(type) : null;
        return toSummaryPage(galleryPostRepository.findByTagName(tagName, galleryType, pageable));
    }

    /**
     * 키워드가 태그(글자 그대로) → 제목에 있는 PUBLIC 작품을 그 순서로 최대 limit개 조회(같은 순서 안에선 좋아요순).
     * AI 컨셉 도우미(기능3)의 "관련 작품" 용도 — 매칭 0건이면 빈 목록(에러 아님).
     * 키워드는 대소문자 무시로 매칭한다.
     */
    public List<GalleryPostSummary> findRelatedByKeywords(List<String> keywords, int limit) {
        if (keywords == null || keywords.isEmpty()) return List.of();

        List<String> normalized = keywords.stream()
                .filter(java.util.Objects::nonNull)
                .map(k -> k.trim().toLowerCase(java.util.Locale.ROOT))
                .filter(s -> !s.isBlank())
                .distinct()
                .toList();
        if (normalized.isEmpty()) return List.of();

        int cap = Math.max(1, Math.min(limit, 12));
        var page = org.springframework.data.domain.PageRequest.of(0, cap);
        // 태그 → 제목 순으로 cap개까지(설명은 우연히 든 낱말로 엉뚱한 작품이 나와 안 봄). 한 글자 낱말('성')은 제목에서 엉뚱한 말('완성')에 걸려 태그에서만 봄
        java.util.LinkedHashMap<Long, GalleryPost> found = new java.util.LinkedHashMap<>();
        galleryPostRepository.findByAnyTagNames(normalized, page).forEach(p -> found.putIfAbsent(p.getPostId(), p));
        List<String> words = normalized.stream().filter(k -> k.length() >= 2).toList();
        for (String w : words) {
            if (found.size() >= cap) break;
            galleryPostRepository.findPublicByTitleContaining(w, page).forEach(p -> found.putIfAbsent(p.getPostId(), p));
        }
        List<GalleryPost> posts = found.values().stream().limit(cap).toList();
        if (posts.isEmpty()) return List.of();

        SummaryMaps maps = loadSummaryMaps(posts);
        return posts.stream()
                .map(p -> GalleryPostSummary.of(
                        p,
                        maps.profileMap().get(p.getUser().getUserId()),
                        maps.tagMap().getOrDefault(p.getPostId(), List.of())))
                .toList();
    }

    // ── 메인페이지(5-A) ─────────────────────────────────────

    /**
     * 이번 주 인기 — 최근 days일 동안 좋아요를 많이 받은 PUBLIC 작품(자유·전용 합침).
     * 그 기간 좋아요가 모자라면 누적 좋아요순으로 남은 자리를 채운다(빈 메인 방지).
     */
    public List<GalleryPostSummary> getTrending(int days, int size) {
        int limit = Math.max(1, Math.min(size, 24));
        java.time.LocalDateTime since = java.time.LocalDateTime.now().minusDays(Math.max(1, Math.min(days, 30)));

        List<Long> ids = galleryPostRepository.findTrendingPostIds(since, limit);
        Map<Long, GalleryPost> byId = galleryPostRepository.findAllById(ids).stream()
                .collect(Collectors.toMap(GalleryPost::getPostId, p -> p));
        List<GalleryPost> posts = new java.util.ArrayList<>(ids.stream().map(byId::get).filter(java.util.Objects::nonNull).toList());

        if (posts.size() < limit) {
            java.util.Set<Long> chosen = new java.util.HashSet<>(ids);
            galleryPostRepository.findTopByLikeCount(org.springframework.data.domain.PageRequest.of(0, limit + chosen.size()))
                    .stream()
                    .filter(p -> !chosen.contains(p.getPostId()))
                    .limit(limit - posts.size())
                    .forEach(posts::add);
        }
        return toSummaryList(posts);
    }

    /** 내가 팔로우한 작가들의 최신 PUBLIC 작품 */
    public Page<GalleryPostSummary> getFollowingFeed(Long userId, Pageable pageable) {
        return toSummaryPage(galleryPostRepository.findFollowingFeed(userId, pageable));
    }

    // 유저가 좋아요한 게시물 목록 (본인 포함 타인도 PUBLIC만 노출)
    public Page<GalleryPostSummary> getLikedPosts(Long userId, Pageable pageable) {
        return toSummaryPage(
                galleryPostRepository.findLikedByUser(userId, Visibility.PUBLIC, pageable));
    }

    // 여러 작가의 대표작(포트폴리오) 일괄 조회 — authorId → 최신 PUBLIC top-N summary
    // 카드 목록의 카드별 N+1을 한 번의 배치 호출로 대체하기 위한 용도
    public Map<Long, List<GalleryPostSummary>> getPortfolios(List<Long> authorIds, int perAuthor) {
        if (authorIds == null || authorIds.isEmpty()) return Map.of();
        int limit = Math.max(1, Math.min(perAuthor, 12)); // 1~12 상한

        List<GalleryPost> posts = galleryPostRepository.findTopNByAuthors(authorIds, limit);
        if (posts.isEmpty()) return Map.of();

        SummaryMaps maps = loadSummaryMaps(posts);

        // authorId로 그룹핑 (쿼리에서 user_id, rn 순 정렬 → 작가별 최신순 유지)
        return posts.stream().collect(Collectors.groupingBy(
                p -> p.getUser().getUserId(),
                Collectors.mapping(p -> GalleryPostSummary.of(
                                p,
                                maps.profileMap().get(p.getUser().getUserId()),
                                maps.tagMap().getOrDefault(p.getPostId(), List.of())),
                        Collectors.toList())
        ));
    }

    // ──────────────────────────────────────────────
    // 좋아요
    // ──────────────────────────────────────────────

    @Transactional
    public boolean toggleLike(Long userId, Long postId) {
        GalleryPost post = galleryPostRepository.findById(postId)
                .orElseThrow(() -> new CustomException(ErrorCode.POST_NOT_FOUND));

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new CustomException(ErrorCode.USER_NOT_FOUND));

        var existing = likeRepository
                .findByUser_UserIdAndTargetIdAndTargetType(userId, postId, TARGET_TYPE);

        if (existing.isPresent()) {
            likeRepository.delete(existing.get());
            post.decrementLikeCount();
            return false;
        } else {
            // 새 좋아요만 비공개 검사 — 공개일 때 눌러 둔 좋아요는 작품이 비공개가 돼도 취소할 수 있게
            requireViewable(post, userId);
            likeRepository.save(Like.builder()
                    .user(user)
                    .targetId(postId)
                    .targetType(TARGET_TYPE)
                    .build());
            post.incrementLikeCount();
            return true;
        }
    }

    // ──────────────────────────────────────────────
    // 댓글
    // ──────────────────────────────────────────────

    @Transactional
    public GalleryCommentResponse createComment(Long userId, Long postId,
                                                GalleryCommentCreateRequest request) {
        GalleryPost post = galleryPostRepository.findById(postId)
                .orElseThrow(() -> new CustomException(ErrorCode.POST_NOT_FOUND));
        requireViewable(post, userId);

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new CustomException(ErrorCode.USER_NOT_FOUND));

        GalleryComment parent = null;
        if (request.getParentId() != null) {
            parent = galleryCommentRepository.findById(request.getParentId())
                    .orElseThrow(() -> new CustomException(ErrorCode.COMMENT_NOT_FOUND));
            // 답글의 부모는 같은 작품의 댓글이어야 함(다른 작품 댓글 id로 답글이 엮이는 것 방지)
            if (!parent.getPost().getPostId().equals(postId)) {
                throw new CustomException(ErrorCode.COMMENT_NOT_FOUND);
            }
        }

        GalleryComment comment = GalleryComment.builder()
                .post(post)
                .user(user)
                .parent(parent)
                .content(request.getContent())
                .build();

        galleryCommentRepository.save(comment);
        post.incrementCommentCount();

        // 작품 소유자에게 댓글 알림 (본인 댓글은 NotificationService에서 제외)
        eventPublisher.publishEvent(NotificationEvent.of(
                post.getUser().getUserId(), userId, NotificationType.GALLERY_COMMENT, postId));

        Profile profile = profileRepository.findByUser_UserId(userId).orElse(null);
        return GalleryCommentResponse.of(comment, profile);
    }

    public Page<GalleryCommentResponse> getComments(Long postId, Long currentUserId, Pageable pageable) {
        GalleryPost post = galleryPostRepository.findById(postId)
                .orElseThrow(() -> new CustomException(ErrorCode.POST_NOT_FOUND));
        requireViewable(post, currentUserId);

        Page<GalleryComment> comments = galleryCommentRepository
                .findByPost_PostIdAndParentIsNull(postId, pageable);

        // 댓글 작성자 프로필을 일괄 조회
        List<Long> userIds = comments.stream()
                .map(c -> c.getUser().getUserId())
                .distinct()
                .toList();

        Map<Long, Profile> profileMap = profileRepository.findAllByUser_UserIdIn(userIds)
                .stream()
                .collect(Collectors.toMap(p -> p.getUser().getUserId(), p -> p));

        return comments.map(c ->
                GalleryCommentResponse.of(c, profileMap.get(c.getUser().getUserId())));
    }

    @Transactional
    public void deleteComment(Long userId, Long postId, Long commentId) {
        GalleryComment comment = galleryCommentRepository.findById(commentId)
                .orElseThrow(() -> new CustomException(ErrorCode.COMMENT_NOT_FOUND));

        // 댓글이 요청한 게시글에 속하는지 검증
        if (!comment.getPost().getPostId().equals(postId)) {
            throw new CustomException(ErrorCode.COMMENT_NOT_FOUND);
        }

        // 이미 지운 댓글 — 다시 지우면 댓글 수가 또 줄어들던 문제
        if (comment.isDeleted()) {
            throw new CustomException(ErrorCode.COMMENT_NOT_FOUND);
        }

        if (!comment.getUser().getUserId().equals(userId)) {
            throw new CustomException(ErrorCode.ACCESS_DENIED);
        }

        comment.softDelete();
        comment.getPost().decrementCommentCount();
    }

    // ──────────────────────────────────────────────
    // 내부 헬퍼
    // ──────────────────────────────────────────────

    /** 비공개 작품은 작성자만 — 상세·댓글 조회·댓글 작성·좋아요 공용(한 곳에서 같은 규칙) */
    private void requireViewable(GalleryPost post, Long currentUserId) {
        if (post.getVisibility() == Visibility.PRIVATE
                && !post.getUser().getUserId().equals(currentUserId)) {
            throw new CustomException(ErrorCode.ACCESS_DENIED);
        }
    }

    // 응답 조립 + 전용 갤러리 download 마스킹.
    // download=false(또는 미지정)이고 요청자가 작성자가 아니면 .ppit file_url 을 노출하지 않는다.
    private GalleryPostResponse buildResponse(GalleryPost post, Profile profile,
                                              List<String> imageUrls, List<String> tags,
                                              boolean isLiked, Long currentUserId) {
        PaletteData palette = fromJson(post.getPaletteData(), PaletteData.class);
        DedicatedVisibility visibility = fromJson(post.getDedicatedVisibility(), DedicatedVisibility.class);

        boolean isOwner = currentUserId != null && post.getUser().getUserId().equals(currentUserId);
        boolean downloadAllowed = visibility != null && Boolean.TRUE.equals(visibility.download());
        String fileUrl = (isOwner || downloadAllowed) ? post.getFileUrl() : null;

        return GalleryPostResponse.of(post, profile, imageUrls, tags, isLiked,
                fileUrl, palette, visibility);
    }

    // 구조체 → JSON 문자열 (JSONB 저장용). 직렬화 실패는 예외 전파 — null로 삼키면 데이터 조용히 유실.
    private String toJson(Object value) {
        if (value == null) return null;
        try {
            return objectMapper.writeValueAsString(value);
        } catch (RuntimeException e) {
            throw new CustomException(ErrorCode.INTERNAL_SERVER_ERROR, e);
        }
    }

    // JSON 문자열 → 구조체. null/공백/파싱 실패 시 null (읽기 경로 — 저장된 값이 깨져도 GET 전체를 막지 않음, 마스킹 기본값 안전).
    private <T> T fromJson(String json, Class<T> type) {
        if (json == null || json.isBlank()) return null;
        try {
            return objectMapper.readValue(json, type);
        } catch (RuntimeException e) {
            return null;
        }
    }

    private void saveImages(GalleryPost post, List<String> imageUrls) {
        if (imageUrls == null) return;
        for (int i = 0; i < imageUrls.size(); i++) {
            galleryImageRepository.save(GalleryImage.builder()
                    .post(post)
                    .imageUrl(imageUrls.get(i))
                    .sortOrder(i)
                    .build());
        }
    }

    private List<String> saveTags(GalleryPost post, List<String> tagNames) {
        if (tagNames == null) return List.of();
        for (String name : tagNames) {
            Tag tag = tagRepository.findByTagName(name)
                    .orElseGet(() -> tagRepository.save(Tag.builder().tagName(name).build()));
            tag.increasePostCount();
            postTagRepository.save(PostTag.builder().post(post).tag(tag).build());
        }
        return tagNames;
    }

    private Page<GalleryPostSummary> toSummaryPage(Page<GalleryPost> posts) {
        SummaryMaps maps = loadSummaryMaps(posts.getContent());
        return posts.map(p -> GalleryPostSummary.of(
                p,
                maps.profileMap().get(p.getUser().getUserId()),
                maps.tagMap().getOrDefault(p.getPostId(), List.of())
        ));
    }

    /** 순서를 유지한 채 요약 DTO 목록으로(작성자·태그 배치 조회) */
    /** 작품 목록 → 카드 요약(작성자·태그 일괄 조회). 챌린지 참가작 목록에서도 사용 */
    public List<GalleryPostSummary> toSummaryList(List<GalleryPost> posts) {
        if (posts.isEmpty()) return List.of();
        SummaryMaps maps = loadSummaryMaps(posts);
        return posts.stream()
                .map(p -> GalleryPostSummary.of(
                        p,
                        maps.profileMap().get(p.getUser().getUserId()),
                        maps.tagMap().getOrDefault(p.getPostId(), List.of())))
                .toList();
    }

    // 요약 DTO 조립용 프로필/태그 맵 묶음
    private record SummaryMaps(Map<Long, Profile> profileMap, Map<Long, List<String>> tagMap) {}

    // 게시물 목록의 작성자 프로필·태그를 각각 한 번의 쿼리로 일괄 조회 (N+1 방지, 공용)
    private SummaryMaps loadSummaryMaps(List<GalleryPost> posts) {
        List<Long> userIds = posts.stream()
                .map(p -> p.getUser().getUserId())
                .distinct()
                .toList();

        Map<Long, Profile> profileMap = profileRepository.findAllByUser_UserIdIn(userIds)
                .stream()
                .collect(Collectors.toMap(p -> p.getUser().getUserId(), p -> p));

        List<Long> postIds = posts.stream().map(GalleryPost::getPostId).toList();
        Map<Long, List<String>> tagMap = postTagRepository.findByPost_PostIdIn(postIds)
                .stream()
                .collect(Collectors.groupingBy(
                        pt -> pt.getPost().getPostId(),
                        Collectors.mapping(pt -> pt.getTag().getTagName(), Collectors.toList())
                ));

        return new SummaryMaps(profileMap, tagMap);
    }
}
