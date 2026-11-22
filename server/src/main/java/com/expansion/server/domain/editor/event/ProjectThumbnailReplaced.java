package com.expansion.server.domain.editor.event;

public record ProjectThumbnailReplaced(Long projectId, Long ownerId, String previousUrl) {
}
