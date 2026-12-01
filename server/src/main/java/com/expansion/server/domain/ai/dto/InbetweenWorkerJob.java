package com.expansion.server.domain.ai.dto;

/**
 * 작업기(학교 3090)에 넘기는 작업 — 종류(type)에 따라 쓰는 칸이 다름.
 *
 * @param jobId     작업 번호
 * @param type      inbetween(가운데 프레임) · shade(AI 명암 후보, 12-01)
 * @param imageA    inbetween: 앞 키프레임 PNG base64(검사 끝난 것, 접두어 없음)
 * @param imageC    inbetween: 뒤 키프레임 PNG base64
 * @param candidate inbetween: 후보 번호(작업기가 % 3으로 모델을 고름), shade는 0
 * @param image     shade: 평면 그림 PNG base64
 * @param angle     shade: 광원 각도(135 · 90 · 45)
 */
public record InbetweenWorkerJob(String jobId, String type, String imageA, String imageC, int candidate,
                                 String image, Integer angle) {
}
