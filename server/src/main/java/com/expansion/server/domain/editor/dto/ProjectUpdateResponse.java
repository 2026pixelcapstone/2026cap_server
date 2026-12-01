package com.expansion.server.domain.editor.dto;

import com.expansion.server.domain.editor.entity.Project;

import lombok.Builder;
import lombok.Getter;

@Getter 
@Builder
public class ProjectUpdateResponse {
    
    private String title;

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
