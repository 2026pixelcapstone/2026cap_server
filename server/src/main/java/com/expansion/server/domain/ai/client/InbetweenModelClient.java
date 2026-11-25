package com.expansion.server.domain.ai.client;

import com.expansion.server.global.exception.CustomException;
import com.expansion.server.global.exception.ErrorCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.util.Map;
import java.util.Set;

/**
 * 가운데 프레임 생성 — 자체 생성 모델 파이썬 서비스(ml/serve /inbetween/jobs) 호출 클라이언트.
 *
 * <p>명암(ShadeModelClient)과 주소를 따로 둠: 생성은 GPU가 있는 기계(배포 서버 1050·학교 3090 등)로 옮길 수 있게
 * {@code inbetween.base-url}만 바꾸면 되도록. 다른 기계에서 부르면 {@code inbetween.key}를 X-PP-Key 헤더로 보냄
 * (파이썬은 PP_KEY가 있을 때만 검사). 생성은 오래 걸려(1~2분) 요청 한 번에 기다리지 않고
 * 작업을 만든 뒤 상태를 따로 물음 → 두 호출 모두 짧아 시한 10초.
 */
@Slf4j
@Component
public class InbetweenModelClient {

    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(2);
    private static final Duration READ_TIMEOUT = Duration.ofSeconds(10);
    private static final Set<Integer> INPUT_REJECTED = Set.of(400, 413, 422);

    private final boolean enabled;
    private final String baseUrl;
    private final String key;
    private final RestClient restClient;

    public InbetweenModelClient(
            @Value("${inbetween.enabled:false}") boolean enabled,
            @Value("${inbetween.base-url:http://127.0.0.1:8090}") String baseUrl,
            @Value("${inbetween.key:}") String key) {
        this.enabled = enabled;
        this.baseUrl = baseUrl;
        this.key = key;
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(CONNECT_TIMEOUT);
        factory.setReadTimeout(READ_TIMEOUT);
        this.restClient = RestClient.builder().requestFactory(factory).build();
    }

    /** 파이썬 작업 상태 응답 그대로(error는 로그에만 — 사용자에게는 정해진 문구) */
    public record PyJob(String jobId, String status, Integer candidate, Integer ahead,
                        String image, String model, Long elapsedMs, String error) {
    }

    /** @return 작업 번호 */
    public String createJob(String imageA, String imageC, int candidate) {
        PyJob res = call("작업 만들기", () -> restClient.post()
                .uri(baseUrl + "/inbetween/jobs")
                .headers(h -> { if (!key.isBlank()) h.set("X-PP-Key", key); })
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("imageA", imageA, "imageC", imageC, "candidate", candidate))
                .retrieve()
                .body(PyJob.class));
        if (res.jobId() == null || !res.jobId().matches("[0-9a-f]{32}")) {
            throw new CustomException(ErrorCode.AI_SUGGEST_FAILED);
        }
        return res.jobId();
    }

    /** @param jobId 서비스가 검사한 32자리 16진수 */
    public PyJob getJob(String jobId) {
        return call("상태 보기", () -> restClient.get()
                .uri(baseUrl + "/inbetween/jobs/" + jobId)
                .headers(h -> { if (!key.isBlank()) h.set("X-PP-Key", key); })
                .retrieve()
                .body(PyJob.class));
    }

    private PyJob call(String what, java.util.function.Supplier<PyJob> req) {
        if (!enabled) {
            throw new CustomException(ErrorCode.INBETWEEN_UNAVAILABLE);
        }
        try {
            PyJob res = req.get();
            if (res == null) {
                throw new CustomException(ErrorCode.AI_SUGGEST_FAILED);
            }
            return res;
        } catch (CustomException e) {
            throw e;
        } catch (HttpClientErrorException e) {
            int status = e.getStatusCode().value();
            if (status == 404 && e.getResponseBodyAsString().contains("\"JOB_NOT_FOUND\"")) {
                throw new CustomException(ErrorCode.INBETWEEN_JOB_NOT_FOUND, e);
            }
            if (INPUT_REJECTED.contains(status)) {
                log.warn("[AI] 중간 동작 서비스가 입력을 거절({}): {} {}", what, status, e.getResponseBodyAsString());
                throw new CustomException(ErrorCode.INVALID_INPUT, e);
            }
            // 401(키 불일치)·404(주소 틀림) 등 — 입력이 아니라 설정 문제
            log.error("[AI] 중간 동작 서비스 연동 오류({}): {} {}", what, status, e.getMessage());
            throw new CustomException(ErrorCode.INBETWEEN_UNAVAILABLE, e);
        } catch (HttpServerErrorException e) {
            if (e.getStatusCode().value() == 503 && e.getResponseBodyAsString().contains("\"QUEUE_FULL\"")) {
                throw new CustomException(ErrorCode.INBETWEEN_BUSY, e);
            }
            log.error("[AI] 중간 동작 서비스 호출 실패({}): {}", what, e.getMessage());
            throw new CustomException(ErrorCode.INBETWEEN_UNAVAILABLE, e);
        } catch (ResourceAccessException e) {
            // 꺼짐·시한 초과
            log.error("[AI] 중간 동작 서비스 호출 실패({}): {}", what, e.getMessage());
            throw new CustomException(ErrorCode.INBETWEEN_UNAVAILABLE, e);
        } catch (Exception e) {
            log.error("[AI] 중간 동작 서비스 응답 처리 실패({})", what, e);
            throw new CustomException(ErrorCode.AI_SUGGEST_FAILED, e);
        }
    }
}
