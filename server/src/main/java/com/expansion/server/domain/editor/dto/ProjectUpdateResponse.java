package com.expansion.server.domain.editor.dto;

import com.expansion.server.domain.editor.entity.Project;
import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.Builder;
import lombok.Getter;

@Getter 
@Builder
public class ProjectUpdateResponse {
    
    private String title;

    // boolean 게터가 'public'으로 직렬화되는 것 방지 → 'isPublic' 키로 고정
    @Getter(onMethod_ = @JsonProperty("isPublic"))
    private boolean isPublic;

    private String thumbnailUrl;

    public static ProjectUpdateResponse of(Project project){
        return ProjectUpdateResponse.builder()
        .title(project.getTitle())
        .isPublic(project.isPublic())
        .thumbnailUrl(project.getThumbnailUrl())
        .build();
    }
}
