package com.expansion.server.domain.ai.service;

import com.expansion.server.domain.ai.dto.InbetweenJobRequest;
import com.expansion.server.domain.ai.dto.InbetweenJobResponse;
import com.expansion.server.domain.ai.dto.InbetweenWorkerJob;
import com.expansion.server.domain.ai.dto.InbetweenWorkerResult;
import com.expansion.server.domain.ai.dto.ShadeGenJobRequest;
import com.expansion.server.domain.ai.dto.ShadeGenJobResponse;
import com.expansion.server.domain.ai.dto.ShadeSuggestResponse;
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
import java.util.Collection;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;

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
 *
 * <p>(12-01) AI 명암 후보(명암 S1 생성 모델)도 같은 대기열·같은 작업기·같은 키로 처리 — 작업 종류(type) inbetween · shade.
 * 사용자당 진행 중 1개는 종류마다 따로(패널이 달라 한쪽이 다른 쪽을 1분 넘게 막지 않게), 전체 진행 중 8개는 합쳐서(GPU 하나).
 * 작업기는 claim 본문 types로 할 수 있는 종류를 알림 — 없으면 옛 작업기로 보고 중간 동작만 넘김. '작업기 살아 있음'도 종류마다 따로 기록해
 * 명암을 모르는 작업기만 떠 있으면 명암 작업은 만들 때 바로 503(5분 기다렸다 실패하지 않게).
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
    static final String INBETWEEN = "inbetween";
    static final String SHADE = "shade";
    static final Set<Integer> SHADE_ANGLES = Set.of(135, 90, 45);       // 명암 S1이 학습한 빛(ml/serve/gen.py SHADE_LIGHTS)
    private static final Pattern HEX = Pattern.compile("^#[0-9A-Fa-f]{6}$");
    private static final List<String> RAMP_KEYS = List.of("-2", "-1", "0", "1", "2");

    private static final class Job {
        final String id, type;
        final Long userId;
        final int w, h, candidate;
        final Integer angle;
        final Instant created;
        String imageA, imageC;     // 가져간 뒤에는 버림(shade는 imageA에 그림 한 장)
        String status = "queued";  // queued · running · done · failed
        Instant claimed, finished;
        String image, model, levels;
        List<ShadeSuggestResponse.Material> materials;
        Long elapsedMs;

        Job(String id, String type, Long userId, int w, int h, int candidate, Integer angle, String a, String c, Instant created) {
            this.id = id; this.type = type; this.userId = userId; this.w = w; this.h = h; this.candidate = candidate;
            this.angle = angle; this.imageA = a; this.imageC = c; this.created = created;
        }

        boolean active() {
            return "queued".equals(status) || "running".equals(status);
        }
    }

    private final boolean enabled;
    private final byte[] workerKey;
    private final Clock clock;
    private final LinkedHashMap<String, Job> jobs = new LinkedHashMap<>();   // 넣은 순서 = 처리 순서
    private final Map<String, Instant> workerSeen = new HashMap<>();     // 종류 → 그 종류를 할 수 있는 작업기가 마지막으로 물은 때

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
        int[] sa = pngSize(a, ErrorCode.INBETWEEN_IMAGE_TOO_LARGE);
        int[] sc = pngSize(c, ErrorCode.INBETWEEN_IMAGE_TOO_LARGE);
        if (sa[0] != sc[0] || sa[1] != sc[1]) {
            throw new CustomException(ErrorCode.INBETWEEN_SIZE_MISMATCH);
        }
        String id = enqueue(INBETWEEN, userId, sa, req.candidate(), null, a, c);
        return InbetweenJobResponse.queued(id);
    }

    public synchronized InbetweenJobResponse get(Long userId, String jobId) {
        Job j = mine(INBETWEEN, userId, jobId);
        return switch (j.status) {
            case "queued" -> new InbetweenJobResponse(j.id, "queued", ahead(j), null, null, null);
            case "done" -> new InbetweenJobResponse(j.id, "done", null, j.image, j.model, j.elapsedMs);
            default -> new InbetweenJobResponse(j.id, j.status, null, null, null, null);
        };
    }

    /** AI 명암 후보 작업 만들기 — 빛 세 방향만, 그림은 긴 변 124칸 이하(불투명 칸 수·색 수는 작업기가 shade.analyze로 검사 → 실패) */
    public ShadeGenJobResponse createShade(Long userId, ShadeGenJobRequest req) {
        if (!SHADE_ANGLES.contains(req.angle())) {
            throw new CustomException(ErrorCode.SHADE_GEN_BAD_ANGLE);
        }
        String img = strip(req.imageBase64());
        int[] s = pngSize(img, ErrorCode.SHADE_GEN_IMAGE_TOO_LARGE);
        String id = enqueue(SHADE, userId, s, 0, req.angle(), img, null);
        return ShadeGenJobResponse.of(id, "queued", null);
    }

    public synchronized ShadeGenJobResponse getShade(Long userId, String jobId) {
        Job j = mine(SHADE, userId, jobId);
        return switch (j.status) {
            case "queued" -> ShadeGenJobResponse.of(j.id, "queued", ahead(j));
            case "done" -> new ShadeGenJobResponse(j.id, "done", null, j.w, j.h, j.angle, j.levels, j.materials, j.model, j.elapsedMs);
            default -> ShadeGenJobResponse.of(j.id, j.status, null);
        };
    }

    private synchronized String enqueue(String type, Long userId, int[] size, int candidate, Integer angle, String a, String c) {
        boolean shade = SHADE.equals(type);
        Instant now = clock.instant();
        sweep(now);
        if (!enabled || workerSeen.getOrDefault(type, Instant.EPOCH).plus(WORKER_ALIVE).isBefore(now)) {
            throw new CustomException(shade ? ErrorCode.SHADE_GEN_UNAVAILABLE : ErrorCode.INBETWEEN_UNAVAILABLE);
        }
        if (jobs.values().stream().anyMatch(j -> j.active() && j.type.equals(type) && j.userId.equals(userId))) {
            throw new CustomException(shade ? ErrorCode.SHADE_GEN_JOB_ACTIVE : ErrorCode.INBETWEEN_JOB_ACTIVE);
        }
        if (jobs.values().stream().filter(Job::active).count() >= MAX_ACTIVE) {
            throw new CustomException(shade ? ErrorCode.SHADE_GEN_BUSY : ErrorCode.INBETWEEN_BUSY);
        }
        String id = UUID.randomUUID().toString().replace("-", "");
        jobs.put(id, new Job(id, type, userId, size[0], size[1], candidate, angle, a, c, now));
        return id;
    }

    /** 내 작업(종류도 맞아야) — 남의 번호·다른 종류 번호는 없는 것처럼 404 */
    private Job mine(String type, Long userId, String jobId) {
        sweep(clock.instant());
        Job j = jobs.get(jobId);
        if (j == null || !j.userId.equals(userId) || !j.type.equals(type)) {
            throw new CustomException(ErrorCode.INBETWEEN_JOB_NOT_FOUND);
        }
        return j;
    }

    private int ahead(Job j) {
        return (int) jobs.values().stream().filter(x -> x.active() && x.created.isBefore(j.created)).count();
    }

    // ---------------- 작업기(학교 3090) ----------------

    /** X-PP-Worker-Key 확인(시간이 같게 비교). 키를 설정하지 않았으면 모두 거절 */
    public void checkWorker(String key) {
        if (workerKey.length == 0 || key == null
                || !MessageDigest.isEqual(workerKey, key.getBytes(StandardCharsets.UTF_8))) {
            throw new CustomException(ErrorCode.UNAUTHORIZED);
        }
    }

    /**
     * 작업기가 할 수 있는 종류 중 가장 먼저 들어온 대기 작업을 넘김(없으면 null). 묻는 것 자체가 그 종류의 '작업기 살아 있음' 신호.
     * types가 비어 있으면 옛 작업기(12-01 전 코드) — 중간 동작만.
     */
    public synchronized InbetweenWorkerJob claim(Collection<String> types) {
        Set<String> can = (types == null || types.isEmpty()) ? Set.of(INBETWEEN)
                : Set.copyOf(types.stream().filter(t -> INBETWEEN.equals(t) || SHADE.equals(t)).toList());
        Instant now = clock.instant();
        can.forEach(t -> workerSeen.put(t, now));
        sweep(now);
        for (Job j : jobs.values()) {
            if ("queued".equals(j.status) && can.contains(j.type)) {
                j.status = "running";
                j.claimed = now;
                InbetweenWorkerJob out = SHADE.equals(j.type)
                        ? new InbetweenWorkerJob(j.id, SHADE, null, null, 0, j.imageA, j.angle)
                        : new InbetweenWorkerJob(j.id, INBETWEEN, j.imageA, j.imageC, j.candidate, null, null);
                j.imageA = j.imageC = null;
                return out;
            }
        }
        return null;
    }

    public void result(String jobId, InbetweenWorkerResult res) {
        boolean failed = res.error() != null && !res.error().isBlank();
        synchronized (this) {
            sweep(clock.instant());
            Job j = jobs.get(jobId);
            if (j == null || !"running".equals(j.status)) {          // 이미 시간 초과로 끝났거나 없음
                throw new CustomException(ErrorCode.INBETWEEN_JOB_NOT_FOUND);
            }
            if (SHADE.equals(j.type)) {
                shadeResult(j, res, failed);
                return;
            }
            int[] s = null;
            if (!failed) {
                if (res.image() == null || res.image().isBlank()) {
                    throw new CustomException(ErrorCode.INVALID_INPUT);
                }
                s = pngSize(res.image(), ErrorCode.INBETWEEN_IMAGE_TOO_LARGE);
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

    /** 명암 결과 — 작업기도 믿지 않음: 단계 문자열 길이 w×h·글자 '0'~'4'·'.', 재질 색 형식. 어긋나면 실패로 끝내고 502 */
    private void shadeResult(Job j, InbetweenWorkerResult res, boolean failed) {
        j.finished = clock.instant();
        if (failed) {
            j.status = "failed";
            log.warn("[AI] 명암 후보 생성 실패 job={}: {}", j.id, res.error());
            return;
        }
        if (!validShade(res.levels(), res.materials(), j.w, j.h)) {
            j.status = "failed";
            log.error("[AI] 명암 후보 결과 형식 오류 job={} ({}×{})", j.id, j.w, j.h);
            throw new CustomException(ErrorCode.SHADE_GEN_FAILED);
        }
        j.status = "done";
        j.levels = res.levels();
        j.materials = List.copyOf(res.materials());
        j.model = res.model();
        j.elapsedMs = res.elapsedMs();
    }

    static boolean validShade(String levels, List<ShadeSuggestResponse.Material> materials, int w, int h) {
        if (levels == null || levels.length() != w * h || materials == null || materials.isEmpty()) {
            return false;
        }
        for (int i = 0; i < levels.length(); i++) {
            char c = levels.charAt(i);
            if (c != '.' && (c < '0' || c > '4')) {
                return false;
            }
        }
        for (ShadeSuggestResponse.Material m : materials) {
            Map<String, String> ramp = m == null ? null : m.ramp();
            if (ramp == null || m.base() == null || !HEX.matcher(m.base()).matches()
                    || !RAMP_KEYS.stream().allMatch(k -> ramp.get(k) != null && HEX.matcher(ramp.get(k)).matches())) {
                return false;
            }
        }
        return true;
    }

    /** 시간 초과 → 실패, 오래된 끝난 작업 → 지움 */
    private void sweep(Instant now) {
        for (Job j : jobs.values()) {
            if ("queued".equals(j.status) && j.created.plus(QUEUE_MAX).isBefore(now)
                    || "running".equals(j.status) && j.claimed.plus(RUN_MAX).isBefore(now)) {
                log.warn("[AI] 생성 작업 시간 초과 job={} type={} ({})", j.id, j.type, j.status);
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
    private int[] pngSize(String base64, ErrorCode tooLarge) {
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
                throw new CustomException(tooLarge);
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
