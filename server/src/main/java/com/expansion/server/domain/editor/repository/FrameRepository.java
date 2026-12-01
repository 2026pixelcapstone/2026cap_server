package com.expansion.server.domain.editor.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import com.expansion.server.domain.editor.entity.Frame;

public interface FrameRepository extends JpaRepository<Frame, Long> {
    // 특정 프레임에 속한 프레임을 순서대로 조회
    List<Frame> findByProject_ProjectIdOrderByFrameOrderAsc(Long projectId);

    // 레이어가 없는 프레임도 0으로 포함한다.
    @Query("select count(l) from Frame f left join f.layers l "
            + "where f.project.projectId = :projectId group by f.frameId")
    List<Long> countLayersByProject(@Param("projectId") Long projectId);

    @Transactional
    void deleteByProject_ProjectId(Long projectId);

}
