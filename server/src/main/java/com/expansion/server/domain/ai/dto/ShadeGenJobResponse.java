package com.expansion.server.domain.ai.dto;

import java.util.List;

/**
 * AI 명암 후보 작업 상태.
 *
 * @param jobId     작업 번호
 * @param status    queued(대기) · running(만드는 중) · done(완료) · failed(실패)
 * @param ahead     queued일 때 내 앞에 있는 작업 수(중간 동작 작업 포함 — 같은 GPU)
 * @param width     done일 때 그림 너비(요청 그림과 같음)
 * @param height    done일 때 그림 높이
 * @param angle     done일 때 광원 각도
 * @param levels    done일 때 단계 문자열(행 우선, 길이 width × height, '0'~'4' = −2~+2, '.' = 대상 아님) — 명암 제안 levelsByStrength 값과 같은 형식
 * @param materials done일 때 재질(평면 색)마다 기준색·칸 수·쓴 단계·색 계열 — 명암 제안과 같은 형식
 * @param model     done일 때 쓴 모델(s1_15000)
 * @param elapsedMs done일 때 생성에 걸린 시간(ms)
 */
public record ShadeGenJobResponse(
        String jobId,
        String status,
        Integer ahead,
        Integer width,
        Integer height,
        Integer angle,
        String levels,
        List<ShadeSuggestResponse.Material> materials,
        String model,
        Long elapsedMs
) {
    public static ShadeGenJobResponse of(String jobId, String status, Integer ahead) {
        return new ShadeGenJobResponse(jobId, status, ahead, null, null, null, null, null, null, null);
    }
}
