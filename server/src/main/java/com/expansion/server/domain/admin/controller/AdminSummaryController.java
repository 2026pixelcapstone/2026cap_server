package com.expansion.server.domain.admin.controller;

import com.expansion.server.domain.admin.dto.AdminSummaryResponse;
import com.expansion.server.domain.admin.service.AdminSummaryService;
import com.expansion.server.global.response.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 관리자 대시보드 숫자. 권한은 /api/admin/** → ADMIN(일반 사용자 403, 비로그인 401). */
@RestController
@RequestMapping("/api/admin/summary")
@RequiredArgsConstructor
public class AdminSummaryController {

    private final AdminSummaryService summaryService;

    // GET /api/admin/summary
    @GetMapping
    public ResponseEntity<ApiResponse<AdminSummaryResponse>> summary() {
        return ResponseEntity.ok(ApiResponse.success(summaryService.summary()));
    }
}
