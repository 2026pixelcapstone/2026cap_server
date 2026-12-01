package com.expansion.server.domain.ai.controller;

import com.expansion.server.domain.ai.dto.InbetweenWorkerClaim;
import com.expansion.server.domain.ai.dto.InbetweenWorkerJob;
import com.expansion.server.domain.ai.dto.InbetweenWorkerResult;
import com.expansion.server.domain.ai.service.InbetweenService;
import com.expansion.server.global.response.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * 생성 작업기(학교 3090, ml/serve/worker.py — 가운데 프레임·AI 명암 후보) 전용 — 로그인 대신 X-PP-Worker-Key(설정 inbetween.worker-key).
 * SecurityConfig에서 이 경로만 permitAll, 키는 여기서 매번 확인. 결과 본문 상한은 ShadeBodyLimitFilter.
 */
@RestController
@RequestMapping("/api/ai/inbetween/worker")
@RequiredArgsConstructor
public class InbetweenWorkerController {

    private final InbetweenService inbetweenService;

    /** 대기 작업 하나 가져가기 — 없으면 204. 본문 types = 이 작업기가 할 수 있는 종류(없으면 옛 작업기 → 중간 동작만) */
    @PostMapping("/claim")
    public ResponseEntity<ApiResponse<InbetweenWorkerJob>> claim(
            @RequestHeader(value = "X-PP-Worker-Key", required = false) String key,
            @Valid @RequestBody(required = false) InbetweenWorkerClaim body) {
        inbetweenService.checkWorker(key);
        InbetweenWorkerJob job = inbetweenService.claim(body == null ? null : body.types());
        return job == null ? ResponseEntity.noContent().build() : ResponseEntity.ok(ApiResponse.ok(job));
    }

    /** 결과 올리기(성공 그림 또는 실패) */
    @PostMapping("/jobs/{jobId}/result")
    public ApiResponse<Void> result(
            @RequestHeader(value = "X-PP-Worker-Key", required = false) String key,
            @PathVariable String jobId,
            @Valid @RequestBody InbetweenWorkerResult result) {
        inbetweenService.checkWorker(key);
        inbetweenService.result(jobId, result);
        return ApiResponse.ok("결과를 받았습니다.");
    }
}
