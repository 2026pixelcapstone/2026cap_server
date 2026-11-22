package com.expansion.server.domain.editor.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.transaction.annotation.Transactional;

import com.expansion.server.domain.editor.entity.Frame;

public interface FrameRepository extends JpaRepository<Frame, Long> {
    // 특정 프레임에 속한 프레임을 순서대로 조회
    List<Frame> findByProject_ProjectIdOrderByFrameOrderAsc(Long projectId);

    @Transactional
    void deleteByProject_ProjectId(Long projectId);

}
