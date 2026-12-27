package com.expansion.server.domain.editor.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class ProjectCreateRequest {

    @NotBlank
    @Size(max = 100)
    private String title;

    private String backgroundColor;

    private String thumbnailUrl;

    // 없으면 게터 이름 때문에 'public' 키만 받아 'isPublic'이 무시됨
    @JsonProperty("isPublic")
    private boolean isPublic = false;

    private CanvasSaveRequest canvasSaveRequest;
}
