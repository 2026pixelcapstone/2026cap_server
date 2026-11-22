package com.expansion.server.domain.editor.dto;

import com.expansion.server.domain.editor.entity.Project;

import lombok.Builder;
import lombok.Getter;

@Getter 
@Builder
public class ProjectUpdateResponse {
    
    private String title;

    private boolean isPublic;

    public static ProjectUpdateResponse of(Project project){
        return ProjectUpdateResponse.builder()
        .title(project.getTitle())
        .isPublic(project.isPublic())
        .build();
    }
}
