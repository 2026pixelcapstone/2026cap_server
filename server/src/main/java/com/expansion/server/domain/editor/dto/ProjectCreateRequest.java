package com.expansion.server.domain.editor.dto;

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

    private boolean isPublic = false;

    private CanvasSaveRequest canvasSaveRequest;
}
