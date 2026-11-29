package com.expansion.server.domain.ai.service;

import com.expansion.server.domain.ai.dto.InbetweenJobRequest;
import com.expansion.server.domain.ai.dto.InbetweenJobResponse;
import com.expansion.server.domain.ai.dto.InbetweenWorkerJob;
import com.expansion.server.domain.ai.dto.InbetweenWorkerResult;
import com.expansion.server.global.exception.CustomException;
import com.expansion.server.global.exception.ErrorCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import javax.imageio.stream.MemoryCacheImageInputStream;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 가운데 프레임 생성 — '일 가져가기' 방식(11-26).
 *
 * <p>생성 GPU(학교 3090)는 학내망 주소라 이 서버가 부를 수 없음 → 작업은 이 서버 메모리 대기열에 쌓고,
 * 작업기(ml/serve/worker.py)가 몇 초마다 claim으로 가져가 생성한 뒤 result로 올림. 사용자 화면은 상태만 물음.
 *
 * <p>규칙: 입력은 PNG·긴 변 124칸 이하·같은 크기(픽셀은 풀지 않고 머리에서 크기만), 사용자당 진행 중 1개,
 * 전체 진행 중 8개, 작업기가 30초 넘게 안 물었으면 바로 503(꺼져 있음), 대기 5분·생성 5분 넘으면 실패, 끝난 결과 1시간 보관.
 * 작업 번호는 만든 사람만 조회(남의 번호는 없는 것처럼 404). 서버가 다시 켜지면 진행 중 작업은 사라짐(화면에서 다시 만들기).
 * 서버 1대 전제(메모리 대기열).
 */
@Slf4j
@Service
public class InbetweenService {

    static final int MAX_SIDE = 124;                                    // 학습 데이터 상한(ml/serve/gen.py와 같음)
    static final int MAX_ACTIVE = 8;
    static final Duration WORKER_ALIVE = Duration.ofSeconds(30);        // 작업기는 2초마다 물음
    static final Duration QUEUE_MAX = Duration.ofMinutes(5);
    static final Duration RUN_MAX = Duration.ofMinutes(5);              // 3090 첫 작업 92초(모델 올리기 포함)
    static final Duration KEEP = Duration.ofHours(1);
    static final int MAX_JOBS = 500;                                    // 끝난 것까지 들고 있는 상한(메모리)

    private static final class Job {
        final String id;
        final Long userId;
        final int w, h, candidate;
        final Instant created;
        String imageA, imageC;     // 가져간 뒤에는 버림
        String status = "queued";  // queued · running · done · failed
        Instant claimed, finished;
        String image, model;
        Long elapsedMs;

        Job(String id, Long userId, int w, int h, int candidate, String a, String c, Instant created) {
            this.id = id; this.userId = userId; this.w = w; this.h = h; this.candidate = candidate;
            this.imageA = a; this.imageC = c; this.created = created;
        }

        boolean active() {
            return "queued".equals(status) || "running".equals(status);
        }
    }

    private final boolean enabled;
    private final byte[] workerKey;
    private final Clock clock;
    private final LinkedHashMap<String, Job> jobs = new LinkedHashMap<>();   // 넣은 순서 = 처리 순서
    private Instant workerSeen = Instant.EPOCH;

    @Autowired
    public InbetweenService(@Value("${inbetween.enabled:false}") boolean enabled,
                            @Value("${inbetween.worker-key:}") String workerKey) {
        this(enabled, workerKey, Clock.systemUTC());
    }

    InbetweenService(boolean enabled, String workerKey, Clock clock) {
        this.enabled = enabled;
        this.workerKey = workerKey.getBytes(StandardCharsets.UTF_8);
        this.clock = clock;
    }

    // ---------------- 사용자(에디터) ----------------

    public InbetweenJobResponse create(Long userId, InbetweenJobRequest req) {
        String a = strip(req.imageA());
        String c = strip(req.imageC());
        int[] sa = pngSize(a);
        int[] sc = pngSize(c);
        if (sa[0] != sc[0] || sa[1] != sc[1]) {
            throw new CustomException(ErrorCode.INBETWEEN_SIZE_MISMATCH);
        }
        synchronized (this) {
            Instant now = clock.instant();
            sweep(now);
            if (!enabled || workerSeen.plus(WORKER_ALIVE).isBefore(now)) {
                throw new CustomException(ErrorCode.INBETWEEN_UNAVAILABLE);
            }
            if (jobs.values().stream().anyMatch(j -> j.active() && j.userId.equals(userId))) {
                throw new CustomException(ErrorCode.INBETWEEN_JOB_ACTIVE);
            }
            if (jobs.values().stream().filter(Job::active).count() >= MAX_ACTIVE) {
                throw new CustomException(ErrorCode.INBETWEEN_BUSY);
            }
            String id = UUID.randomUUID().toString().replace("-", "");
            jobs.put(id, new Job(id, userId, sa[0], sa[1], req.candidate(), a, c, now));
            return InbetweenJobResponse.queued(id);
        }
    }

    public synchronized InbetweenJobResponse get(Long userId, String jobId) {
        sweep(clock.instant());
        Job j = jobs.get(jobId);
        if (j == null || !j.userId.equals(userId)) {
            throw new CustomException(ErrorCode.INBETWEEN_JOB_NOT_FOUND);
        }
        return switch (j.status) {
            case "queued" -> {
                int ahead = (int) jobs.values().stream()
                        .filter(x -> x.active() && x.created.isBefore(j.created)).count();
                yield new InbetweenJobResponse(j.id, "queued", ahead, null, null, null);
            }
            case "done" -> new InbetweenJobResponse(j.id, "done", null, j.image, j.model, j.elapsedMs);
            default -> new InbetweenJobResponse(j.id, j.status, null, null, null, null);
        };
    }

    // ---------------- 작업기(학교 3090) ----------------

    /** X-PP-Worker-Key 확인(시간이 같게 비교). 키를 설정하지 않았으면 모두 거절 */
    public void checkWorker(String key) {
        if (workerKey.length == 0 || key == null
                || !MessageDigest.isEqual(workerKey, key.getBytes(StandardCharsets.UTF_8))) {
            throw new CustomException(ErrorCode.UNAUTHORIZED);
        }
    }

    /** 가장 먼저 들어온 대기 작업을 넘김(없으면 null). 묻는 것 자체가 '작업기 살아 있음' 신호 */
    public synchronized InbetweenWorkerJob claim() {
        Instant now = clock.instant();
        workerSeen = now;
        sweep(now);
        for (Job j : jobs.values()) {
            if ("queued".equals(j.status)) {
                j.status = "running";
                j.claimed = now;
                InbetweenWorkerJob out = new InbetweenWorkerJob(j.id, j.imageA, j.imageC, j.candidate);
                j.imageA = j.imageC = null;
                return out;
            }
        }
        return null;
    }

    public void result(String jobId, InbetweenWorkerResult res) {
        boolean failed = res.error() != null && !res.error().isBlank();
        int[] s = null;
        if (!failed) {
            if (res.image() == null || res.image().isBlank()) {
                throw new CustomException(ErrorCode.INVALID_INPUT);
            }
            s = pngSize(res.image());
        }
        synchronized (this) {
            sweep(clock.instant());
            Job j = jobs.get(jobId);
            if (j == null || !"running".equals(j.status)) {          // 이미 시간 초과로 끝났거나 없음
                throw new CustomException(ErrorCode.INBETWEEN_JOB_NOT_FOUND);
            }
            j.finished = clock.instant();
            if (failed) {
                j.status = "failed";
                log.warn("[AI] 중간 프레임 생성 실패 job={}: {}", jobId, res.error());
            } else if (s[0] != j.w || s[1] != j.h) {
                j.status = "failed";
                log.error("[AI] 중간 프레임 크기 불일치 job={}: {}×{} ≠ {}×{}", jobId, s[0], s[1], j.w, j.h);
                throw new CustomException(ErrorCode.INBETWEEN_FAILED);
            } else {
                j.status = "done";
                j.image = res.image();
                j.model = res.model();
                j.elapsedMs = res.elapsedMs();
            }
        }
    }

    /** 시간 초과 → 실패, 오래된 끝난 작업 → 지움 */
    private void sweep(Instant now) {
        for (Job j : jobs.values()) {
            if ("queued".equals(j.status) && j.created.plus(QUEUE_MAX).isBefore(now)
                    || "running".equals(j.status) && j.claimed.plus(RUN_MAX).isBefore(now)) {
                log.warn("[AI] 중간 프레임 시간 초과 job={} ({})", j.id, j.status);
                j.status = "failed";
                j.finished = now;
                j.imageA = j.imageC = null;
            }
        }
        jobs.values().removeIf(j -> !j.active() && j.finished.plus(KEEP).isBefore(now));
        Iterator<Map.Entry<String, Job>> it = jobs.entrySet().iterator();
        while (jobs.size() > MAX_JOBS && it.hasNext()) {                // 넘치면 끝난 것부터 오래된 순으로
            if (!it.next().getValue().active()) {
                it.remove();
            }
        }
    }

    private String strip(String s) {
        int comma = s.indexOf(',');
        return (s.startsWith("data:") && comma > 0) ? s.substring(comma + 1) : s;
    }

    /** PNG 머리에서 크기만 읽음(픽셀은 풀지 않음) */
    private int[] pngSize(String base64) {
        byte[] bytes;
        try {
            bytes = Base64.getDecoder().decode(base64);
        } catch (IllegalArgumentException e) {
            throw new CustomException(ErrorCode.INVALID_INPUT, e);
        }
        if (bytes.length < 8 || (bytes[0] & 0xFF) != 0x89 || bytes[1] != 'P' || bytes[2] != 'N' || bytes[3] != 'G') {
            throw new CustomException(ErrorCode.INVALID_INPUT);
        }
        Iterator<ImageReader> readers = ImageIO.getImageReadersByFormatName("png");
        if (!readers.hasNext()) {
            throw new CustomException(ErrorCode.AI_SUGGEST_FAILED);
        }
        ImageReader reader = readers.next();
        try (ImageInputStream in = new MemoryCacheImageInputStream(new ByteArrayInputStream(bytes))) {
            reader.setInput(in, true, true);
            int w = reader.getWidth(0);
            int h = reader.getHeight(0);
            if (w > MAX_SIDE || h > MAX_SIDE) {
                throw new CustomException(ErrorCode.INBETWEEN_IMAGE_TOO_LARGE);
            }
            return new int[]{w, h};
        } catch (CustomException e) {
            throw e;
        } catch (IOException | RuntimeException e) {
            throw new CustomException(ErrorCode.INVALID_INPUT, e);
        } finally {
            reader.dispose();
        }
    }
}
