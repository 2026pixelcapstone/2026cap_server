package com.expansion.server.domain.editor.event;

import com.expansion.server.domain.editor.repository.ProjectRepository;
import com.expansion.server.global.util.R2Uploader;
import com.expansion.server.global.util.UploadFolder;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.Mockito.*;

class ProjectThumbnailCleanupListenerTest {
    private final R2Uploader uploader = mock(R2Uploader.class);
    private final ProjectRepository projects = mock(ProjectRepository.class);
    @SuppressWarnings("unchecked")
    private final ObjectProvider<R2Uploader> provider = mock(ObjectProvider.class);
    private final ProjectThumbnailCleanupListener listener =
            new ProjectThumbnailCleanupListener(provider, projects);
    private final ProjectThumbnailReplaced event =
            new ProjectThumbnailReplaced(1L, 2L, "https://images/projects/thumbnails/u2/old.png");

    private void ownThumbnail() {
        when(provider.getIfAvailable()).thenReturn(uploader);
        when(uploader.isOwnUpload(event.previousUrl(), 2L, UploadFolder.PROJECT_THUMBNAILS))
                .thenReturn(true);
    }

    @Test
    void deletesUnreferencedOwnedThumbnail() {
        ownThumbnail();
        listener.cleanup(event);
        verify(uploader).delete(event.previousUrl());
    }

    @Test
    void preservesReferencedThumbnail() {
        ownThumbnail();
        when(projects.existsByThumbnailUrl(event.previousUrl())).thenReturn(true);
        listener.cleanup(event);
        verify(uploader, never()).delete(anyString());
    }

    @Test
    void preservesFilesOutsideOwnedThumbnailFolder() {
        when(provider.getIfAvailable()).thenReturn(uploader);
        listener.cleanup(event);
        verify(uploader, never()).delete(anyString());
        verifyNoInteractions(projects);
    }

    @Test
    void deletionFailureDoesNotFailSave() {
        ownThumbnail();
        doThrow(new RuntimeException("R2 unavailable")).when(uploader).delete(event.previousUrl());
        assertDoesNotThrow(() -> listener.cleanup(event));
    }
}
