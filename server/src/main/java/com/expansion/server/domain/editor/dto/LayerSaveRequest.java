package com.expansion.server.domain.editor.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class LayerSaveRequest {

    private Long layerId;

    @NotBlank
    @Size(max = 50)
    private String name;

    private int layerOrder;

    private String blendMode;

    // 없으면 게터 이름 때문에 'locked'·'visible' 키만 받아 보낸 값이 무시됨
    @JsonProperty("isLocked")
    private boolean isLocked;

    // 값을 안 보내면 보이는 레이어로
    @JsonProperty("isVisible")
    private boolean isVisible = true;

    private float opacity;

    private String fileUrl;

    /*
    @Size(max = 1_500_000, message = "픽셀 데이터가 너무 큽니다.")
    private String pixelData; */
}
