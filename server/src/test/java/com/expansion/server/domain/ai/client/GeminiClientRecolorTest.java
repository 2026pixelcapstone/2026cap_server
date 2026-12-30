package com.expansion.server.domain.ai.client;

import com.expansion.server.domain.ai.dto.RecolorRequest;
import com.expansion.server.domain.ai.dto.RecolorResponse;
import com.expansion.server.global.exception.CustomException;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class GeminiClientRecolorTest {

    private static Map<String, Object> part(String kind, Object... nums) {
        return Map.of("label", "부위", "kind", kind, "colors", List.of(nums));
    }

    @Test
    void dropsBadNumbersAndKeepsBasesAligned() {
        // 2번째 부위는 번호가 다 틀려 사라짐 → 남은 부위와 기본색의 짝이 밀리면 안 됨
        Map<String, Object> answer = Map.of(
                "parts", List.of(part("skin", 1, 2), part("clothes", 0, 9), part("이상한종류", 2, 3)),
                "variants", List.of(
                        Map.of("name", " 숲 ", "bases", List.of("#111111", "#222222", "#33aa44")),
                        Map.of("name", "개수 틀림", "bases", List.of("#111111")),
                        Map.of("name", "색 아님", "bases", List.of("red", "#222222", "초록"))));
        RecolorResponse r = GeminiClient.parseRecolor(answer, 3);
        assertEquals(List.of(List.of(0, 1), List.of(2)), r.parts().stream().map(RecolorResponse.Part::colors).toList());
        assertEquals("other", r.parts().get(1).kind());
        assertEquals(1, r.variants().size());
        assertEquals("숲", r.variants().get(0).name());
        assertEquals(List.of("#111111", "#33AA44"), r.variants().get(0).bases());
    }

    @Test
    void rejectsUnusableAnswers() {
        assertThrows(CustomException.class, () -> GeminiClient.parseRecolor(null, 3));
        assertThrows(CustomException.class, () -> GeminiClient.parseRecolor(Map.of("parts", List.of(), "variants", List.of()), 3));
        assertThrows(CustomException.class, () -> GeminiClient.parseRecolor(
                Map.of("parts", List.of(part("hair", 1)), "variants", List.of()), 3));
    }

    /** 앞의 fails번은 status, 그 뒤는 정상 답을 주는 가짜 서버로 부르고 [부른 횟수, 결과(실패면 null)]를 돌려줌 */
    private static Object[] call(int fails, int status) throws Exception {
        AtomicInteger n = new AtomicInteger();
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        ObjectMapper om = new ObjectMapper();
        String inner = om.writeValueAsString(Map.of("parts", List.of(part("clothes", 1)),
                "variants", List.of(Map.of("name", "숲", "bases", List.of("#33AA44")))));
        byte[] ok = om.writeValueAsBytes(Map.of("candidates",
                List.of(Map.of("content", Map.of("parts", List.of(Map.of("text", inner)))))));
        server.createContext("/", ex -> {
            ex.getRequestBody().readAllBytes();
            boolean fail = n.incrementAndGet() <= fails;
            byte[] body = fail ? "{}".getBytes(StandardCharsets.UTF_8) : ok;
            ex.getResponseHeaders().add("Content-Type", "application/json");
            ex.sendResponseHeaders(fail ? status : 200, body.length);
            ex.getResponseBody().write(body);
            ex.close();
        });
        server.start();
        try {
            GeminiClient client = new GeminiClient(true, "k", "m", "http://127.0.0.1:" + server.getAddress().getPort(), om);
            RecolorResponse r = null;
            try {
                r = client.suggestRecolor("aGk=", List.of(new RecolorRequest.UsedColor("#112233", 100)), null);
            } catch (CustomException ignored) {
                // 실패는 null로
            }
            return new Object[]{n.get(), r};
        } finally {
            server.stop(0);
        }
    }

    @Test
    void retriesOnlyWhenBusy() throws Exception {
        Object[] busyThenOk = call(2, 503);
        assertEquals(3, busyThenOk[0]);
        assertNotNull(busyThenOk[1]);

        Object[] alwaysBusy = call(9, 503);
        assertEquals(3, alwaysBusy[0]);
        assertNull(alwaysBusy[1]);

        Object[] quota = call(9, 429);          // 할당량 초과는 다시 불러도 소용없고 사용량만 늘어남
        assertEquals(1, quota[0]);
        assertNull(quota[1]);
    }
}
