package com.expansion.server.domain.ai.controller;

import com.expansion.server.domain.ai.dto.ConceptRequest;
import com.expansion.server.domain.ai.dto.ConceptResponse;
import com.expansion.server.domain.ai.dto.InbetweenJobRequest;
import com.expansion.server.domain.ai.dto.InbetweenJobResponse;
import com.expansion.server.domain.ai.dto.PaletteSuggestRequest;
import com.expansion.server.domain.ai.dto.PaletteSuggestResponse;
import com.expansion.server.domain.ai.dto.RecolorRequest;
import com.expansion.server.domain.ai.dto.RecolorResponse;
import com.expansion.server.domain.ai.dto.ShadeGenJobRequest;
import com.expansion.server.domain.ai.dto.ShadeGenJobResponse;
import com.expansion.server.domain.ai.dto.ShadeSuggestRequest;
import com.expansion.server.domain.ai.dto.ShadeSuggestResponse;
import com.expansion.server.domain.ai.dto.TagPaletteRequest;
import com.expansion.server.domain.ai.service.AiService;
import com.expansion.server.domain.ai.service.InbetweenService;
import com.expansion.server.domain.ai.service.ShadeSuggestService;
import com.expansion.server.global.response.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

/**
 * AI 기능 엔드포인트 (에디터 AI 탭).
 * 로그인 필수(SecurityConfig의 anyRequest().authenticated()로 커버).
 */
@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
public class AiController {

    private final AiService aiService;
    private final ShadeSuggestService shadeSuggestService;
    private final InbetweenService inbetweenService;

    /**
     * 내 작업물 색 추천 — 캔버스 이미지 + 현재 색 + 자연어(선택)를 근거로 어울리는 색 팔레트 제안.
     */
    @PostMapping("/palette-suggest")
    public ApiResponse<PaletteSuggestResponse> suggestPalette(
            @AuthenticationPrincipal Long userId,
            @Valid @RequestBody PaletteSuggestRequest request) {
        return ApiResponse.ok(aiService.suggestPalette(userId, request));
    }

    /**
     * 색 입혀 보기 — 그림의 부위를 나누고 부위마다 새 기본색을 고른 버전들(모양은 그대로, 그늘 계산은 화면).
     */
    @PostMapping("/recolor")
    public ApiResponse<RecolorResponse> suggestRecolor(
            @AuthenticationPrincipal Long userId,
            @Valid @RequestBody RecolorRequest request) {
        return ApiResponse.ok(aiService.suggestRecolor(userId, request));
    }

    /**
     * 태그로 색 찾기 — 태그/키워드(이미지 없음)로 어울리는 색 팔레트 제안.
     */
    @PostMapping("/palette-by-tags")
    public ApiResponse<PaletteSuggestResponse> suggestPaletteByTags(
            @AuthenticationPrincipal Long userId,
            @Valid @RequestBody TagPaletteRequest request) {
        return ApiResponse.ok(aiService.suggestPaletteByTags(userId, request));
    }

    /**
     * 컨셉 도우미 — 자연어 컨셉 설명으로 색 팔레트 + 우리 갤러리의 관련 작품 추천.
     */
    @PostMapping("/concept")
    public ApiResponse<ConceptResponse> suggestConcept(
            @AuthenticationPrincipal Long userId,
            @Valid @RequestBody ConceptRequest request) {
        return ApiResponse.ok(aiService.suggestConcept(userId, request));
    }

    /**
     * 명암 제안(A-3) — 평면 그림 + 광원 방향으로 자체 모델이 칸마다 명암 단계와 재질별 색 계열 제안.
     * 본문 상한은 ShadeBodyLimitFilter, 연타 방지(5초에 한 번)·입력 검사는 ShadeSuggestService.
     */
    @PostMapping("/shade-suggest")
    public ApiResponse<ShadeSuggestResponse> suggestShade(
            @AuthenticationPrincipal Long userId,
            @Valid @RequestBody ShadeSuggestRequest request) {
        return ApiResponse.ok(shadeSuggestService.suggest(userId, request));
    }

    /**
     * 가운데 프레임 만들기 — 앞·뒤 키프레임으로 자체 생성 모델이 가운데 한 장을 그림(1~2분이라 작업 번호로 돌려줌).
     * 본문 상한은 ShadeBodyLimitFilter, 사용자당 진행 중 1개·입력 검사는 InbetweenService.
     */
    @PostMapping("/inbetween/jobs")
    public ApiResponse<InbetweenJobResponse> createInbetweenJob(
            @AuthenticationPrincipal Long userId,
            @Valid @RequestBody InbetweenJobRequest request) {
        return ApiResponse.ok(inbetweenService.create(userId, request));
    }

    /** 가운데 프레임 작업 상태 — 만든 사람만(남의 번호는 404). done이면 그림 포함 */
    @GetMapping("/inbetween/jobs/{jobId}")
    public ApiResponse<InbetweenJobResponse> getInbetweenJob(
            @AuthenticationPrincipal Long userId,
            @PathVariable String jobId) {
        return ApiResponse.ok(inbetweenService.get(userId, jobId));
    }

    /**
     * AI 명암 후보 만들기 — 명암 S1 생성 모델(1분 안팎이라 작업 번호로 돌려줌). 빛 135·90·45만.
     * 가운데 프레임과 같은 작업기·대기열(InbetweenService), 본문 상한은 ShadeBodyLimitFilter.
     */
    @PostMapping("/shade-gen/jobs")
    public ApiResponse<ShadeGenJobResponse> createShadeGenJob(
            @AuthenticationPrincipal Long userId,
            @Valid @RequestBody ShadeGenJobRequest request) {
        return ApiResponse.ok(inbetweenService.createShade(userId, request));
    }

    /** AI 명암 후보 작업 상태 — 만든 사람만(남의 번호는 404). done이면 단계 문자열·재질 색 계열 포함 */
    @GetMapping("/shade-gen/jobs/{jobId}")
    public ApiResponse<ShadeGenJobResponse> getShadeGenJob(
            @AuthenticationPrincipal Long userId,
            @PathVariable String jobId) {
        return ApiResponse.ok(inbetweenService.getShade(userId, jobId));
    }
}
