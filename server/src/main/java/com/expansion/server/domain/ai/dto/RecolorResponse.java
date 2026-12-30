package com.expansion.server.domain.ai.dto;

import java.util.List;

/**
 * 색 입혀 보기 결과 — AI는 부위 나누기와 부위별 기본색만 고르고, 그늘·밝은 색 계산과 버전 고르기는 화면이 한다.
 * 어느 부위에도 없는 색은 바꾸지 않는다.
 */
public record RecolorResponse(List<Part> parts, List<Variant> variants) {

    /**
     * @param label  부위 이름
     * @param kind   skin·eye·outline은 처음에 고정(사용자가 풀 수 있음), 그 밖은 바꿀 수 있는 부위
     * @param colors 요청 colors의 자리(0부터). 한 색은 한 부위에만
     */
    public record Part(String label, String kind, List<Integer> colors) {
    }

    /** @param bases 부위마다 새 기본색(#RRGGBB), parts와 같은 순서. null이면 그 부위는 그대로 */
    public record Variant(String name, List<String> bases) {
    }
}
