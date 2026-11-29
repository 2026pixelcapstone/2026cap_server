package com.expansion.server.domain.ai.dto;

import jakarta.validation.constraints.Size;

/**
 * 작업기(학교 3090)가 올리는 결과 — 성공이면 image·model·elapsedMs, 실패면 error만.
 *
 * @param image     가운데 프레임 PNG base64(입력과 같은 크기 — 서비스가 검사)
 * @param model     실제로 쓴 모델(v9_14000 · v8_14000 · v7_12000)
 * @param elapsedMs 생성에 걸린 시간(ms)
 * @param error     실패 이유(로그에만 남김, 사용자에게는 정해진 문구)
 */
public record InbetweenWorkerResult(
        @Size(max = 200_000) String image,
        @Size(max = 40) String model,
        Long elapsedMs,
        @Size(max = 500) String error
) {
}
