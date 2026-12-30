package com.expansion.server.domain.ai.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * 색 입혀 보기 요청 (에디터 AI 탭 — 색). 그림의 모양은 그대로 두고 색만 바꾼 버전들을 제안받는다.
 *
 * @param imageBase64 지금 프레임 PNG base64(data URL 접두어 허용). 투명한 곳은 회색 바탕으로 채우고 칸을 크게 키워 보냄(모델이 부위를 알아보게).
 * @param colors      그림에 쓴 색 전부 — 많이 쓴 순. 응답의 색 번호는 이 목록의 자리(0부터)
 * @param mood        원하는 느낌(선택)
 */
public record RecolorRequest(
        @NotBlank(message = "이미지가 필요합니다.")
        @Size(max = 2_000_000, message = "이미지가 너무 큽니다.")
        String imageBase64,
        @NotEmpty(message = "그림에 쓴 색이 필요합니다.")
        @Size(max = 64, message = "색이 64개가 넘는 그림은 색 입혀 보기를 할 수 없습니다.")
        List<@NotNull @Valid UsedColor> colors,
        @Size(max = 200, message = "느낌은 200자 이하여야 합니다.")
        String mood
) {
    /** @param percent 그림에서 차지하는 몫(0~100) */
    public record UsedColor(
            @NotNull @Pattern(regexp = "^#[0-9A-Fa-f]{6}$", message = "색상은 #RRGGBB 형식이어야 합니다.") String hex,
            @Min(0) @Max(100) int percent
    ) {
    }
}
