package com.expansion.server.domain.ai.dto;

import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * 작업기(학교 3090)가 올리는 결과 — 실패면 error만.
 * 가운데 프레임 성공: image·model·elapsedMs. AI 명암 후보 성공: levels·materials·model·elapsedMs(서비스가 크기·형식 검사).
 *
 * @param image     가운데 프레임 PNG base64(입력과 같은 크기)
 * @param levels    명암 단계 문자열(행 우선, 길이 w × h, '0'~'4' · '.')
 * @param materials 명암 재질별 색 계열(색 128개 상한 — ml/serve/shade.py MAX_COLORS)
 * @param model     실제로 쓴 모델(v9_14000 · v8_14000 · v7_12000 · s1_15000)
 * @param elapsedMs 생성에 걸린 시간(ms)
 * @param error     실패 이유(로그에만 남김, 사용자에게는 정해진 문구)
 */
public record InbetweenWorkerResult(
        @Size(max = 200_000) String image,
        @Size(max = 124 * 124) String levels,
        @Size(max = 128) List<ShadeSuggestResponse.Material> materials,
        @Size(max = 40) String model,
        Long elapsedMs,
        @Size(max = 500) String error
) {
}
