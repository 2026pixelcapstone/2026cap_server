package com.expansion.server.domain.editor.service;

import com.expansion.server.domain.editor.dto.*;
import com.expansion.server.domain.editor.entity.Frame;
import com.expansion.server.domain.editor.entity.Layer;
import com.expansion.server.domain.editor.entity.Project;
import com.expansion.server.domain.editor.entity.ProjectMember;
import com.expansion.server.domain.editor.repository.FrameRepository;
import com.expansion.server.domain.editor.repository.LayerRepository;
import com.expansion.server.domain.editor.repository.ProjectMemberRepository;
import com.expansion.server.domain.editor.repository.ProjectRepository;
import com.expansion.server.domain.user.entity.User;
import com.expansion.server.domain.user.service.EmailVerificationGuard;
import com.expansion.server.domain.user.repository.UserRepository;
import com.expansion.server.global.exception.CustomException;
import com.expansion.server.global.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.context.ApplicationEventPublisher;
import com.expansion.server.domain.editor.event.ProjectThumbnailReplaced;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.JacksonException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

import java.math.BigInteger;
import java.util.Comparator;
import java.util.ArrayList;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import java.util.stream.Collectors;
import java.util.Objects;
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class EditorService {

    private static final long MAX_PROJECT_PIXELS = 16L * 1024 * 1024;
    private static final int MAX_PROJECT_FRAMES = 100;
    private static final int MAX_FRAME_LAYERS = 20;

    private final ProjectRepository projectRepository;
    private final LayerRepository layerRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final UserRepository userRepository;
    private final FrameRepository frameRepository;
    private final ObjectMapper objectMapper;
    private final ApplicationEventPublisher eventPublisher;

    // 픽셀 예산은 전체 레이어 수와 기존 사용량을 함께 고려해 검증한다.
    private static void validateDimensions(int width, int height) {
        if (width < 1 || height < 1) {
            throw new CustomException(ErrorCode.INVALID_INPUT);
        }
    }

    // 레이어 목록의 유효성 검증
    private static void validateLayers(List<LayerSaveRequest> layers){
        if(layers == null || layers.isEmpty() 
                || layers.stream().anyMatch(Objects::isNull)){
            throw new CustomException(ErrorCode.INVALID_INPUT);
        }
    }

    static void validateResources(int width, int height, CanvasSaveRequest request, BigInteger previousPixels, List<Long> previousLayerCounts) {
        validateDimensions(width, height);

        var frames = request.getFrameSaveRequests();
        if (frames == null || frames.isEmpty() || frames.size() > Math.max(MAX_PROJECT_FRAMES, previousLayerCounts.size())) {
            throw new CustomException(ErrorCode.INVALID_INPUT);
        }

        List<Long> nextLayerCounts = new ArrayList<>();
        long layers = 0;
        for (var frame : frames) {
            if (frame == null) {
                throw new CustomException(ErrorCode.INVALID_INPUT);
            }
            var frameLayer = frame.getLayerSaveRequests();
            validateLayers(frameLayer);
            nextLayerCounts.add((long) frameLayer.size());
            layers += frameLayer.size();
        }
        
        // 전체 교체 요청에는 프레임 ID가 없을 수 있다. 순위별로 비교해 순서 변경을
        // 허용하면서 초과 레이어 수와 초과 프레임 수의 증가를 막는다.
        List<Long> previousSorted = previousLayerCounts.stream()
                .sorted(Comparator.reverseOrder()).toList();
        nextLayerCounts.sort(Comparator.reverseOrder());
        for (int i = 0; i < nextLayerCounts.size(); i++) {
            long previous = i < previousSorted.size() ? previousSorted.get(i) : 0L;
            if (nextLayerCounts.get(i) > Math.max(MAX_FRAME_LAYERS, previous)) {
                throw new CustomException(ErrorCode.INVALID_INPUT);
            }
        }

        // 과거 데이터의 기존 사용량과 새 사용량 모두 오버플로 없이 비교한다.
        BigInteger nextPixels = pixelUsage(width, height, layers);
        BigInteger allowedPixels = previousPixels.max(BigInteger.valueOf(MAX_PROJECT_PIXELS));
        if (nextPixels.compareTo(allowedPixels) > 0) {
            throw new CustomException(ErrorCode.INVALID_INPUT);
        }
    }

    static BigInteger pixelUsage(int width, int height, long layers) {
        return BigInteger.valueOf(width).multiply(BigInteger.valueOf(height))
                .multiply(BigInteger.valueOf(layers));
    }

    @Transactional
    public ProjectResponse createProjectWithCanvas(Long userId, ProjectCreateRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new CustomException(ErrorCode.USER_NOT_FOUND));
        EmailVerificationGuard.assertVerified(user);   // 소프트 게이트 — 미인증 시 프로젝트 생성 불가
        
        CanvasSaveRequest canvasSaveRequest = request.getCanvasSaveRequest();
        validateResources(canvasSaveRequest.getWidth(), canvasSaveRequest.getHeight(), request.getCanvasSaveRequest(), BigInteger.ZERO, List.of());

        Project project;

        project = Project.builder()
            .user(user)
            .title(request.getTitle())
            .width(canvasSaveRequest.getWidth())
            .height(canvasSaveRequest.getHeight())
            .backgroundColor(request.getBackgroundColor())
            .thumbnailUrl(request.getThumbnailUrl())
            .isPublic(request.isPublic())
            .status("ACTIVE")
            .aiAnalyzed(false)
            .build();
        
        if(canvasSaveRequest.getPalette() != null){
            project.updatePaletteData(writePalette(canvasSaveRequest.getPalette()));
        }
        if (Boolean.TRUE.equals(canvasSaveRequest.getExternalImage())) {
            project.markExternalImage();
        }

        projectRepository.save(project);

        List<FrameResponse> frameResponses = new ArrayList<>(); 
        // 프레임 및 레이어 저장 후 ProjectResponse에 CanvasResponse를 포함하여 반환
        for (FrameSaveRequest frameRequest : canvasSaveRequest.getFrameSaveRequests()){
            // Frame Save
            Frame newFrame = Frame.builder()
                    .project(project)
                    .frameOrder(frameRequest.getFrameOrder())
                    .duration(frameRequest.getDuration())
                    .build();
            Frame savedFrame = frameRepository.save(newFrame);
            
            // Layer Save
            List<Layer> newLayers = frameRequest.getLayerSaveRequests().stream()
                    .map(layerReq -> Layer.builder()
                            .frame(savedFrame)
                            .name(layerReq.getName())
                            .layerOrder(layerReq.getLayerOrder())
                            .blendMode(layerReq.getBlendMode())
                            .isLocked(layerReq.isLocked())
                            .isVisible(layerReq.isVisible())
                            .opacity(layerReq.getOpacity())
                            .fileUrl(layerReq.getFileUrl())
                            .build())
                    .collect(Collectors.toList());
            List<Layer> savedLayers = layerRepository.saveAll(newLayers);

            List<LayerResponse> layerResponses = savedLayers.stream()
                    .map(LayerResponse::of)
                    .collect(Collectors.toList());

            FrameResponse frameResponse = FrameResponse.of(savedFrame, layerResponses);
            frameResponses.add(frameResponse);
        }
        CanvasResponse canvasResponse = CanvasResponse.of(frameResponses);    
        return toResponse(project, canvasResponse);
    }

    public ProjectResponse getProject(Long userId, Long projectId) {
        Project project = findActiveProject(projectId);

        boolean isOwner = project.getUser().getUserId().equals(userId);
        boolean isMember = projectMemberRepository.existsByProject_ProjectIdAndUser_UserId(projectId, userId);

        if (!isOwner && !isMember && !project.isPublic()) {
            throw new CustomException(ErrorCode.PROJECT_ACCESS_DENIED);
        }

        List<Frame> frames = frameRepository.findByProject_ProjectIdOrderByFrameOrderAsc(projectId);

        List<FrameResponse> frameResponses = frames.stream()
                .map(f -> {
                    List<LayerResponse> layerResponses = layerRepository
                            .findByFrame_FrameIdOrderByLayerOrderAsc(f.getFrameId())
                            .stream()
                            .map(LayerResponse::of)
                            .collect(Collectors.toList());
                    return FrameResponse.of(f, layerResponses);
                })
                .collect(Collectors.toList());

        CanvasResponse canvasResponse = CanvasResponse.of(frameResponses);
        return toResponse(project, canvasResponse);
    }

    public Page<ProjectSummary> getMyProjects(Long userId, Pageable pageable) {
        return projectRepository.findByUser_UserIdAndStatus(userId, "ACTIVE", pageable)
                .map(ProjectSummary::of);
    }

    @Transactional
    public ProjectUpdateResponse updateProject(Long userId, Long projectId, ProjectUpdateRequest request) {
        Project project = getOwnedProject(userId, projectId);
        boolean isPublic = request.getIsPublic() != null ? request.getIsPublic() : project.isPublic();

        project.updateMetaData(request.getTitle(), isPublic);
        replaceThumbnail(project, request.getThumbnailUrl()); // 썸네일 교체 시 이벤트 전파
        return ProjectUpdateResponse.of(project);
    }

    @Transactional
    public void deleteProject(Long userId, Long projectId) {
        Project project = getOwnedProject(userId, projectId);
        project.softDelete();
    }

    @Transactional
    public ProjectResponse saveCanvasData(Long userId, Long projectId, CanvasSaveRequest requests) {
        Project project = findActiveProject(projectId);
    
        boolean isOwner = project.getUser().getUserId().equals(userId);
        boolean isMember = projectMemberRepository.existsByProject_ProjectIdAndUser_UserId(projectId, userId);

        if (!isOwner && !isMember) {
            throw new CustomException(ErrorCode.PROJECT_ACCESS_DENIED);
        }

        int projWidth = requests.getWidth();
        int proHeight = requests.getHeight();

        // 크기 변경·프레임 삭제 전에 DB에 저장된 전체 사용량을 계산한다.
        List<Long> previousLayerCounts = frameRepository.countLayersByProject(projectId);
        long previousLayerCount = previousLayerCounts.stream()
                .mapToLong(count -> Objects.requireNonNull(count).longValue())
                .sum();
        BigInteger previousPixels = pixelUsage(project.getWidth(), project.getHeight(), previousLayerCount);
        validateResources(projWidth, proHeight, requests, previousPixels, previousLayerCounts);

        replaceThumbnail(project, requests.getThumbnailUrl());

        // 팔레트: 보낸 경우에만 갱신(null이면 기존 유지)
        if (requests.getPalette() != null) {
            project.updatePaletteData(writePalette(requests.getPalette()));
        }
        // 외부 이미지 표시: 켜기만(한 번 켜지면 끄지 않음)
        if (Boolean.TRUE.equals(requests.getExternalImage())) {
            project.markExternalImage();
        }

        // 프로젝트의 기존 프레임 삭제(레이어도 함께 삭제됨)
        frameRepository.deleteByProject_ProjectId(projectId);
        frameRepository.flush();

        project.updateCanvasSpec(projWidth, proHeight);

        List<FrameResponse> frameResponses = new ArrayList<>();
        
        // 프레임 및 레이어 저장 후 ProjectResponse에 CanvasResponse를 포함하여 반환
        for (FrameSaveRequest frameRequest : requests.getFrameSaveRequests()){
                // Frame 저장
                Frame newFrame = Frame.builder()
                        .project(project)
                        .frameOrder(frameRequest.getFrameOrder())
                        .duration(frameRequest.getDuration())
                        .build();
                Frame savedFrame = frameRepository.save(newFrame);
                
                // Layer 저장
                List<Layer> newLayers = frameRequest.getLayerSaveRequests().stream()
                        .map(layerReq -> Layer.builder()
                                .frame(savedFrame)
                                .name(layerReq.getName())
                                .layerOrder(layerReq.getLayerOrder())
                                .blendMode(layerReq.getBlendMode())
                                .isLocked(layerReq.isLocked())
                                .isVisible(layerReq.isVisible())
                                .opacity(layerReq.getOpacity())
                                .fileUrl(layerReq.getFileUrl())
                                .build())
                        .collect(Collectors.toList());
                List<Layer> savedLayers = layerRepository.saveAll(newLayers);

                List<LayerResponse> layerResponses = savedLayers.stream()
                        .map(LayerResponse::of)
                        .collect(Collectors.toList());

                FrameResponse frameResponse = FrameResponse.of(savedFrame, layerResponses);
                frameResponses.add(frameResponse);
        }

        CanvasResponse canvasResponse = CanvasResponse.of(frameResponses);
        return toResponse(project, canvasResponse);
    }

    @Transactional
    public void addMember(Long ownerId, Long projectId, Long targetUserId) {
        Project project = getOwnedProject(ownerId, projectId);

        User targetUser = userRepository.findById(targetUserId)
                .orElseThrow(() -> new CustomException(ErrorCode.USER_NOT_FOUND));

        if (projectMemberRepository.existsByProject_ProjectIdAndUser_UserId(projectId, targetUserId)) {
            return;
        }

        User owner = userRepository.findById(ownerId)
                .orElseThrow(() -> new CustomException(ErrorCode.USER_NOT_FOUND));

        ProjectMember member = ProjectMember.builder()
                .project(project)
                .user(targetUser)
                .inviter(owner)
                .permission("VIEW")
                .build();

        projectMemberRepository.save(member);
    }

    @Transactional
    public void removeMember(Long ownerId, Long projectId, Long targetUserId) {
        getOwnedProject(ownerId, projectId);

        ProjectMember member = projectMemberRepository
                .findByProject_ProjectIdAndUser_UserId(projectId, targetUserId)
                .orElseThrow(() -> new CustomException(ErrorCode.PROJECT_NOT_FOUND));

        projectMemberRepository.delete(member);
    }

    /** 삭제(DELETED)된 프로젝트는 없는 것으로 취급 */
    private Project findActiveProject(Long projectId) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new CustomException(ErrorCode.PROJECT_NOT_FOUND));
        if (project.isDeleted()) {
            throw new CustomException(ErrorCode.PROJECT_NOT_FOUND);
        }
        return project;
    }

    private ProjectResponse toResponse(Project project, CanvasResponse canvasResponse) {
        return ProjectResponse.of(project, canvasResponse, readPalette(project.getPaletteData()));
    }

    private String writePalette(List<String> colors) {
        List<String> normalized = colors.stream().map(c -> c.toLowerCase(java.util.Locale.ROOT)).distinct().toList();
        try {
            return objectMapper.writeValueAsString(normalized);
        } catch (JacksonException e) {
            throw new CustomException(ErrorCode.INVALID_INPUT, e);
        }
    }

    /** 옛 데이터·깨진 값은 팔레트 없음(null)으로 — 프로젝트 열기를 막지 않음 */
    private List<String> readPalette(String json) {
        if (json == null || json.isBlank()) return null;
        try {
            return objectMapper.readValue(json, new TypeReference<List<String>>() {});
        } catch (JacksonException e) {
            log.warn("프로젝트 팔레트 읽기 실패 — 무시: {}", e.getMessage());
            return null;
        }
    }

    /** 프로젝트 썸네일 교체 시 이벤트 전파 */
    private void replaceThumbnail(Project project, String nextThumbnailUrl) {
        String previousUrl = project.getThumbnailUrl();
        if (nextThumbnailUrl == null || Objects.equals(previousUrl, nextThumbnailUrl)) {
            return;
        }
        if (nextThumbnailUrl.isBlank()) {
            throw new CustomException(ErrorCode.INVALID_INPUT);
        }

        project.updateThumbnailUrl(nextThumbnailUrl);

        // 이전 썸네일이 있으면 삭제 이벤트를 발행한다. (공유 갤러리·에셋 파일과 과거 경로는 자동 삭제하지 않는다.)
        if (previousUrl != null && !previousUrl.isBlank()) {
            // 삭제 이벤트는 트랜잭션 커밋 후에 실행되도록 설정되어 있으므로, 여기서 바로 삭제하지 않고 이벤트를 발행한다.
            eventPublisher.publishEvent(new ProjectThumbnailReplaced(
                    project.getProjectId(), project.getUser().getUserId(), previousUrl));
        }
    }

    private Project getOwnedProject(Long userId, Long projectId) {
        Project project = findActiveProject(projectId);

        if (!project.getUser().getUserId().equals(userId)) {
            throw new CustomException(ErrorCode.PROJECT_ACCESS_DENIED);
        }

        return project;
    }
}
