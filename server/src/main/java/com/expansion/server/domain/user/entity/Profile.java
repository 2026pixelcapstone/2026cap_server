package com.expansion.server.domain.user.entity;

import jakarta.persistence.*;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "profiles")
@Getter
@NoArgsConstructor
public class Profile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "profile_id")
    private Long profileId;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @Column(nullable = false, unique = true, length = 50)
    private String nickname;

    @Column(length = 255)
    private String bio;

    @Column(name = "website_url", length = 255)
    private String websiteUrl;

    @Column(name = "profile_image_url", length = 500)
    private String profileImageUrl;

    /** 프로필 배너 — 서버가 업로드한 URL만(POST /api/users/me/banner-image) */
    @Column(name = "banner_url", length = 500)
    private String bannerUrl;

    @Column(name = "follower_count", nullable = false)
    private int followerCount;

    @Column(name = "following_count", nullable = false)
    private int followingCount;

    @Column(name = "is_public", nullable = false)
    private boolean isPublic;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @Builder
    public Profile(User user, String nickname, String bio, String websiteUrl,
                   String profileImageUrl, boolean isPublic) {
        this.user = user;
        this.nickname = nickname;
        this.bio = bio;
        this.websiteUrl = websiteUrl;
        this.profileImageUrl = profileImageUrl;
        this.followerCount = 0;
        this.followingCount = 0;
        this.isPublic = isPublic;
    }

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    /** 프로필 텍스트 정보 수정 — 프로필 이미지는 changeProfileImage로만 바꿈(PATCH가 사진을 지우지 않도록) */
    public void update(String nickname, String bio, String websiteUrl, boolean isPublic) {
        this.nickname = nickname;
        this.bio = bio;
        this.websiteUrl = websiteUrl;
        this.isPublic = isPublic;
        this.updatedAt = LocalDateTime.now();
    }

    /** 탈퇴 계정 닉네임 접두사 — 가입·닉네임 변경에서 막아 둔다(먼저 쓰이면 탈퇴 시 nickname UNIQUE 위반, 탈퇴자 흉내도 방지) */
    public static final String WITHDRAWN_NICKNAME_PREFIX = "탈퇴한사용자_";

    /**
     * 회원 탈퇴 — 댓글·리뷰·거래 기록에는 이 닉네임이 '탈퇴한 사용자'로 보인다(원래 닉네임은 다시 쓸 수 있게 풀림).
     * 사진·배너는 호출 전에 removeProfileImage·removeBanner로 R2까지 정리한다.
     */
    public void anonymize(Long userId) {
        this.nickname = WITHDRAWN_NICKNAME_PREFIX + userId;
        this.bio = null;
        this.websiteUrl = null;
        this.profileImageUrl = null;
        this.bannerUrl = null;
        this.followerCount = 0;
        this.followingCount = 0;
        this.isPublic = false;
        this.updatedAt = LocalDateTime.now();
    }

    /** 프로필 이미지 교체/제거(null) — 서버가 업로드한 URL만 들어옴 */
    public void changeProfileImage(String profileImageUrl) {
        this.profileImageUrl = profileImageUrl;
        this.updatedAt = LocalDateTime.now();
    }

    /** 프로필 배너 교체/제거(null) — 서버가 업로드한 URL만 들어옴 */
    public void changeBanner(String bannerUrl) {
        this.bannerUrl = bannerUrl;
        this.updatedAt = LocalDateTime.now();
    }

    public void increaseFollowerCount() {
        this.followerCount++;
        this.updatedAt = LocalDateTime.now();
    }

    public void decreaseFollowerCount() {
        if (this.followerCount > 0) this.followerCount--;
        this.updatedAt = LocalDateTime.now();
    }

    public void increaseFollowingCount() {
        this.followingCount++;
        this.updatedAt = LocalDateTime.now();
    }

    public void decreaseFollowingCount() {
        if (this.followingCount > 0) this.followingCount--;
        this.updatedAt = LocalDateTime.now();
    }
}
