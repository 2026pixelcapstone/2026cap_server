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
    private final ObjectProvider<R2Uploader> uploaderProvider; // 실제로 필요한 경우에만 R2Uploader를 주입받도록 ObjectProvider 사용
    private final ProjectRepository projectRepository;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT) // 트랜잭션 커밋 후에 실행되도록 설정
    @Transactional(propagation = Propagation.REQUIRES_NEW) // 새로운 트랜잭션에서 실행되도록 설정
    public void cleanup(ProjectThumbnailReplaced event) {
        try {
            R2Uploader uploader = uploaderProvider.getIfAvailable();
            // 삭제할 파일이 허용된 경로에 있고, 해당 파일이 현재 프로젝트의 썸네일로 사용되지 않는 경우에만 삭제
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
