package com.expansion.server.domain.ai.dto;

import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * 작업기 묻기 본문(12-01) — 이 작업기가 할 수 있는 작업 종류(inbetween · shade).
 * 본문이 없거나 types가 없으면 옛 작업기로 보고 중간 동작(inbetween)만 넘김 → 옛 코드 작업기가 명암 작업을 가져가지 않음.
 */
public record InbetweenWorkerClaim(
        @Size(max = 8) List<@Size(max = 20) String> types
) {
}
