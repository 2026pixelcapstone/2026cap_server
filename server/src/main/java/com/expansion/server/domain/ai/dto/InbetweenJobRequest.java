package com.expansion.server.domain.ai.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 가운데 프레임 생성 작업 만들기 (에디터 AI 탭 — 자체 생성 모델).
 *
 * @param imageA    앞 키프레임 PNG base64(data URL 접두어 허용), 긴 변 124칸 이하
 * @param imageC    뒤 키프레임 PNG base64, A와 같은 캔버스 크기
 * @param candidate 몇 번째 후보인지(0부터). 파이썬이 % 3으로 모델을 고름(0 v9 점 궤적 · 1 v8 뼈대 · 2 v7)
 */
public record InbetweenJobRequest(
        @NotBlank(message = "앞 프레임 이미지가 필요합니다.")
        @Size(max = 200_000, message = "이미지가 너무 큽니다.")
        String imageA,

        @NotBlank(message = "뒤 프레임 이미지가 필요합니다.")
        @Size(max = 200_000, message = "이미지가 너무 큽니다.")
        String imageC,

        @NotNull(message = "후보 번호가 필요합니다.")
        @Min(value = 0, message = "후보 번호는 0 이상입니다.")
        @Max(value = 99, message = "후보 번호는 99 이하입니다.")
        Integer candidate
) {
}
