package com.expansion.server.domain.ai.dto;

/**
 * 작업기(학교 3090)에 넘기는 가운데 프레임 작업.
 *
 * @param jobId     작업 번호
 * @param imageA    앞 키프레임 PNG base64(검사 끝난 것, 접두어 없음)
 * @param imageC    뒤 키프레임 PNG base64
 * @param candidate 후보 번호(작업기가 % 3으로 모델을 고름)
 */
public record InbetweenWorkerJob(String jobId, String imageA, String imageC, int candidate) {
}
