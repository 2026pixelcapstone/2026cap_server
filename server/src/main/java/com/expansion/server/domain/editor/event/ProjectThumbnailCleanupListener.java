package com.expansion.server.domain.editor.event;

import com.expansion.server.domain.editor.repository.ProjectRepository;
import com.expansion.server.global.util.R2Uploader;
import com.expansion.server.global.util.UploadFolder;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Slf4j
@Component
@RequiredArgsConstructor
public class ProjectThumbnailCleanupListener {
    private final ObjectProvider<R2Uploader> uploaderProvider;
    private final ProjectRepository projectRepository;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void cleanup(ProjectThumbnailReplaced event) {
        try {
            R2Uploader uploader = uploaderProvider.getIfAvailable();
            // 공유 갤러리·에셋 파일과 과거 경로는 자동 삭제하지 않는다.
            if (uploader == null || !uploader.isOwnUpload(
                    event.previousUrl(), event.ownerId(), UploadFolder.PROJECT_THUMBNAILS)) {
                return;
            }
            if (!projectRepository.existsByThumbnailUrl(event.previousUrl())) {
                uploader.delete(event.previousUrl());
            }
        } catch (RuntimeException e) {
            // DB 저장은 이미 성공했다. 파일 정리 실패가 저장 실패로 전파되지 않게 한다.
            log.warn("프로젝트 썸네일 정리 실패: projectId={}, url={}",
                    event.projectId(), event.previousUrl(), e);
        }
    }
}
