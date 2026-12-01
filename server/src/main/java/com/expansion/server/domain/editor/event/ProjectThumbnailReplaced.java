package com.expansion.server.domain.editor.event;

// 저장 커밋 후 이전 썸네일을 정리할 수 있도록 프로젝트 ID, 소유자 ID, 이전 URL을 전달한다.
public record ProjectThumbnailReplaced(Long projectId, Long ownerId, String previousUrl) {
}
