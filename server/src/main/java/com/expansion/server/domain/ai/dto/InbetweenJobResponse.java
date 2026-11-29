package com.expansion.server.domain.ai.dto;

/**
 * 가운데 프레임 생성 작업 상태.
 *
 * @param jobId     작업 번호
 * @param status    queued(대기) · running(만드는 중) · done(완료) · failed(실패)
 * @param ahead     queued일 때 내 앞에 있는 작업 수
 * @param image     done일 때 가운데 프레임 PNG base64(A와 같은 캔버스 크기)
 * @param model     done일 때 실제로 쓴 모델(v9_14000 · v8_14000 · v7_12000)
 * @param elapsedMs done일 때 생성에 걸린 시간(ms)
 */
public record InbetweenJobResponse(
        String jobId,
        String status,
        Integer ahead,
        String image,
        String model,
        Long elapsedMs
) {
    public static InbetweenJobResponse queued(String jobId) {
        return new InbetweenJobResponse(jobId, "queued", null, null, null, null);
    }
}
