package com.expansion.server.domain.ai.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * AI 명암 후보 작업 만들기 (에디터 명암 패널 — 명암 S1 생성 모델, 1분 안팎이라 작업 번호로 돌려줌).
 *
 * @param imageBase64 현재 프레임에서 불투명 부분을 잘라 낸 PNG base64(data URL 접두어 허용), 긴 변 124칸 이하
 * @param angle       광원 각도(°) — 학습한 세 방향만: 135 왼쪽 위 · 90 위 · 45 오른쪽 위
 */
public record ShadeGenJobRequest(
        @NotBlank(message = "이미지가 필요합니다.")
        @Size(max = 200_000, message = "이미지가 너무 큽니다.")
        String imageBase64,

        @NotNull(message = "광원 각도가 필요합니다.")
        Integer angle
) {
}
