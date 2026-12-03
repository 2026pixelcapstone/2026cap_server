package com.expansion.server.domain.editor.dto;

import java.util.List;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class CanvasSaveRequest {
    private List<FrameSaveRequest> frameSaveRequests;

    /** 프로젝트 팔레트(#RRGGBB 또는 #RRGGBBAA). 목록이 null이면 기존 팔레트 유지, 빈 목록이면 비움. 칸 하나가 null이면 400(@Pattern은 null을 통과시킴) */
    @Size(max = 256)
    private List<@NotNull @Pattern(regexp = "^#[0-9a-fA-F]{6}([0-9a-fA-F]{2})?$") String> palette;
    
    /** true면 프로젝트에 '외부 이미지 사용' 표시를 켬. false·null은 기존 값 유지(끄지 않음) */
    private Boolean externalImage;

    private int width;
    private int height;

    /** 새 썸네일 URL. null이면 기존 썸네일을 유지한다. */
    @Size(max = 500)
    private String thumbnailUrl;
}
