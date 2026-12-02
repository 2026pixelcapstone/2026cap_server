package com.expansion.server.domain.user.controller;

import com.expansion.server.global.exception.ErrorCode;
import com.expansion.server.domain.user.dto.PasswordChangeRequest;
import com.expansion.server.domain.user.dto.PopularUserResponse;
import com.expansion.server.domain.user.dto.ProfileUpdateRequest;
import com.expansion.server.domain.user.dto.SalesSummaryResponse;
import com.expansion.server.domain.user.dto.TokenResponse;
import com.expansion.server.domain.user.dto.UserProfileResponse;
import com.expansion.server.domain.user.dto.WithdrawalRequest;
import com.expansion.server.domain.user.service.AccountWithdrawalService;
import com.expansion.server.domain.user.service.PasswordService;
import com.expansion.server.domain.user.service.PopularUserService;
import com.expansion.server.domain.user.service.SalesSummaryService;
import com.expansion.server.domain.user.service.UserService;
import com.expansion.server.global.response.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;
    private final AccountWithdrawalService accountWithdrawalService;
    private final PasswordService passwordService;
    private final PopularUserService popularUserService;
    private final SalesSummaryService salesSummaryService;

    private Long resolveUserId(Long principal) {
        if (principal != null) return principal;
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof Long id) return id;
        return null;
    }

    /**
     * PATCH /api/users/me/password
     * 비밀번호 변경(로그인 필수) — 현재 비밀번호 확인. 성공 시 다른 기기는 로그아웃, 현재 기기용 새 토큰 응답
     */
    @PatchMapping("/me/password")
    public ResponseEntity<ApiResponse<TokenResponse>> changePassword(
            @AuthenticationPrincipal Long userId,
            @Valid @RequestBody PasswordChangeRequest request) {
        TokenResponse tokens = passwordService.changePassword(
                resolveUserId(userId), request.getCurrentPassword(), request.getNewPassword());
        return ResponseEntity.ok(ApiResponse.ok("비밀번호가 변경되었습니다. 다른 기기에서는 로그아웃됩니다.", tokens));
    }

    /**
     * POST /api/users/me/withdrawal
     * 회원 탈퇴(로그인 필수) — 비밀번호(소셜 전용은 닉네임)로 본인 확인, 진행 중 거래가 있으면 409.
     * 성공 후 토큰은 모두 무효(갱신 토큰 삭제 + 계정 상태 확인) — 프론트는 바로 로그아웃 처리.
     */
    @PostMapping("/me/withdrawal")
    public ResponseEntity<ApiResponse<Void>> withdraw(
            @AuthenticationPrincipal Long userId,
            @Valid @RequestBody WithdrawalRequest request) {
        accountWithdrawalService.withdraw(resolveUserId(userId), request.getPassword(), request.getConfirmNickname());
        return ResponseEntity.ok(ApiResponse.ok("탈퇴가 완료되었습니다. 그동안 이용해 주셔서 감사합니다."));
    }

    /**
     * GET /api/users/me/sales-summary
     * 내 판매 리포트(메인 왼쪽 레일) — 에셋 판매·무료 취득·커미션 수익. 본인만(로그인 필수, 다른 사람 id는 받지 않음)
     */
    @GetMapping("/me/sales-summary")
    public ResponseEntity<ApiResponse<SalesSummaryResponse>> getMySalesSummary(
            @AuthenticationPrincipal Long userId) {
        Long resolvedId = resolveUserId(userId);
        if (resolvedId == null) return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(ApiResponse.fail(ErrorCode.UNAUTHORIZED));
        return ResponseEntity.ok(ApiResponse.ok(salesSummaryService.getMySummary(resolvedId)));
    }

    /**
     * GET /api/users/me
     * 내 프로필 조회 (로그인 필수)
     */
    @GetMapping("/me")
    public ResponseEntity<ApiResponse<UserProfileResponse>> getMyProfile(
            @AuthenticationPrincipal Long userId) {
        return ResponseEntity.ok(ApiResponse.ok(userService.getMyProfile(userId)));
    }

    /**
     * PATCH /api/users/me
     * 내 프로필 수정 (로그인 필수)
     */
    @PatchMapping("/me")
    public ResponseEntity<ApiResponse<UserProfileResponse>> updateMyProfile(
            @AuthenticationPrincipal Long userId,
            @Valid @RequestBody ProfileUpdateRequest request) {

        // Spring Security 7에서 @AuthenticationPrincipal이 null 반환하는 경우 대비 fallback
        Long resolvedId = userId;
        if (resolvedId == null) {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            Object principal = auth != null ? auth.getPrincipal() : null;
            log.warn("@AuthenticationPrincipal returned null — SecurityContext auth present={}, principal type={}",
                    auth != null, principal != null ? principal.getClass().getSimpleName() : "null");
            if (auth != null && auth.getPrincipal() instanceof Long id) {
                resolvedId = id;
            }
        }

        if (resolvedId == null) {
            log.error("PATCH /api/users/me: userId를 확인할 수 없습니다. 인증 토큰을 확인하세요.");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(ApiResponse.fail(ErrorCode.UNAUTHORIZED));
        }

        return ResponseEntity.ok(ApiResponse.ok(userService.updateProfile(resolvedId, request)));
    }

    /**
     * POST /api/users/me/profile-image (multipart: file)
     * 프로필 이미지 업로드/교체 — PNG·JPEG·GIF·WebP, 최대 2MB. 저장 경로는 서버가 결정.
     */
    @PostMapping(value = "/me/profile-image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<UserProfileResponse>> uploadProfileImage(
            @AuthenticationPrincipal Long userId,
            @RequestParam("file") MultipartFile file) {
        Long resolvedId = resolveUserId(userId);
        if (resolvedId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(ApiResponse.fail(ErrorCode.UNAUTHORIZED));
        }
        return ResponseEntity.ok(ApiResponse.ok(userService.uploadProfileImage(resolvedId, file)));
    }

    /**
     * DELETE /api/users/me/profile-image
     * 프로필 이미지 제거(기본 아바타로)
     */
    @DeleteMapping("/me/profile-image")
    public ResponseEntity<ApiResponse<UserProfileResponse>> removeProfileImage(
            @AuthenticationPrincipal Long userId) {
        Long resolvedId = resolveUserId(userId);
        if (resolvedId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(ApiResponse.fail(ErrorCode.UNAUTHORIZED));
        }
        return ResponseEntity.ok(ApiResponse.ok(userService.removeProfileImage(resolvedId)));
    }

    /**
     * POST /api/users/me/banner-image (multipart: file)
     * 프로필 배너 업로드/교체 — PNG·JPEG·GIF·WebP, 최대 5MB. 저장 경로는 서버가 결정.
     */
    @PostMapping(value = "/me/banner-image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<UserProfileResponse>> uploadBanner(
            @AuthenticationPrincipal Long userId,
            @RequestParam("file") MultipartFile file) {
        Long resolvedId = resolveUserId(userId);
        if (resolvedId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(ApiResponse.fail(ErrorCode.UNAUTHORIZED));
        }
        return ResponseEntity.ok(ApiResponse.ok(userService.uploadBanner(resolvedId, file)));
    }

    /**
     * DELETE /api/users/me/banner-image
     * 프로필 배너 제거(기본 배경으로)
     */
    @DeleteMapping("/me/banner-image")
    public ResponseEntity<ApiResponse<UserProfileResponse>> removeBanner(
            @AuthenticationPrincipal Long userId) {
        Long resolvedId = resolveUserId(userId);
        if (resolvedId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(ApiResponse.fail(ErrorCode.UNAUTHORIZED));
        }
        return ResponseEntity.ok(ApiResponse.ok(userService.removeBanner(resolvedId)));
    }

    /**
     * GET /api/users/popular?days=7&size=8
     * 메인 인기 작가(비로그인 허용) — 최근 기간 받은 좋아요순, 모자라면 팔로워순으로 채움
     */
    @GetMapping("/popular")
    public ResponseEntity<ApiResponse<List<PopularUserResponse>>> getPopularUsers(
            @RequestParam(defaultValue = "7") int days,
            @RequestParam(defaultValue = "8") int size) {
        return ResponseEntity.ok(ApiResponse.ok(popularUserService.getPopular(days, size)));
    }

    /**
     * GET /api/users/by-nickname/{nickname}
     * 닉네임으로 유저 프로필 조회 (프로필 페이지용)
     */
    @GetMapping("/by-nickname/{nickname}")
    public ResponseEntity<ApiResponse<UserProfileResponse>> getUserByNickname(
            @PathVariable String nickname,
            @AuthenticationPrincipal Long currentUserId) {
        return ResponseEntity.ok(ApiResponse.ok(userService.getUserByNickname(nickname, resolveUserId(currentUserId))));
    }

    /**
     * GET /api/users/{userId}
     * 특정 유저 프로필 조회
     * - 로그인 상태면 isFollowing 포함
     * - 비로그인 상태면 isFollowing = false
     */
    @GetMapping("/{userId}")
    public ResponseEntity<ApiResponse<UserProfileResponse>> getUserProfile(
            @PathVariable Long userId,
            @AuthenticationPrincipal Long currentUserId) {
        return ResponseEntity.ok(ApiResponse.ok(userService.getUserProfile(userId, resolveUserId(currentUserId))));
    }

    /**
     * POST /api/users/{userId}/follow
     * 팔로우 (로그인 필수)
     */
    @PostMapping("/{userId}/follow")
    public ResponseEntity<ApiResponse<Void>> follow(
            @PathVariable Long userId,
            @AuthenticationPrincipal Long currentUserId) {
        Long resolvedId = resolveUserId(currentUserId);
        if (resolvedId == null) return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(ApiResponse.fail(ErrorCode.UNAUTHORIZED));
        userService.follow(resolvedId, userId);
        return ResponseEntity.ok(ApiResponse.ok("팔로우 했습니다."));
    }

    /**
     * DELETE /api/users/{userId}/follow
     * 언팔로우 (로그인 필수)
     */
    @DeleteMapping("/{userId}/follow")
    public ResponseEntity<ApiResponse<Void>> unfollow(
            @PathVariable Long userId,
            @AuthenticationPrincipal Long currentUserId) {
        Long resolvedId = resolveUserId(currentUserId);
        if (resolvedId == null) return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(ApiResponse.fail(ErrorCode.UNAUTHORIZED));
        userService.unfollow(resolvedId, userId);
        return ResponseEntity.ok(ApiResponse.ok("언팔로우 했습니다."));
    }

    /**
     * GET /api/users/{userId}/followers
     * 팔로워 목록 조회
     */
    @GetMapping("/{userId}/followers")
    public ResponseEntity<ApiResponse<List<UserProfileResponse>>> getFollowers(
            @PathVariable Long userId) {
        return ResponseEntity.ok(ApiResponse.ok(userService.getFollowers(userId)));
    }

    /**
     * GET /api/users/{userId}/following
     * 팔로잉 목록 조회
     */
    @GetMapping("/{userId}/following")
    public ResponseEntity<ApiResponse<List<UserProfileResponse>>> getFollowing(
            @PathVariable Long userId) {
        return ResponseEntity.ok(ApiResponse.ok(userService.getFollowing(userId)));
    }
}
