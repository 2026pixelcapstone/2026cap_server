package com.expansion.server.domain.editor.dto;

import com.expansion.server.domain.editor.entity.Layer;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@Builder
public class LayerResponse {

    private Long layerId;
    private String name;
    private int layerOrder;
    private String blendMode;
    // boolean 게터가 'locked'·'visible'로 직렬화되는 것 방지 → 키 고정
    @Getter(onMethod_ = @JsonProperty("isLocked"))
    private boolean isLocked;
    @Getter(onMethod_ = @JsonProperty("isVisible"))
    private boolean isVisible;
    private float opacity;
    private String fileUrl;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static LayerResponse of(Layer layer) {
        return LayerResponse.builder()
                .layerId(layer.getLayerId())
                .name(layer.getName())
                .layerOrder(layer.getLayerOrder())
                .blendMode(layer.getBlendMode())
                .isLocked(layer.isLocked())
                .isVisible(layer.isVisible())
                .opacity(layer.getOpacity())
                .fileUrl(layer.getFileUrl())
                .createdAt(layer.getCreatedAt())
                .updatedAt(layer.getUpdatedAt())
                .build();
    }
}
