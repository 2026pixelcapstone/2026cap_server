package com.expansion.server.domain.ai.service;

import com.expansion.server.domain.ai.client.InbetweenModelClient;
import com.expansion.server.domain.ai.client.InbetweenModelClient.PyJob;
import com.expansion.server.domain.ai.dto.InbetweenJobRequest;
import com.expansion.server.domain.ai.dto.InbetweenJobResponse;
import com.expansion.server.global.exception.CustomException;
import com.expansion.server.global.exception.ErrorCode;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import javax.imageio.stream.MemoryCacheImageInputStream;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.time.Duration;
import java.util.Base64;
import java.util.Iterator;
import java.util.Set;

/**
 * 가운데 프레임 생성 — 키프레임 두 장을 검사해 파이썬 생성 서비스에 작업으로 넘기고, 상태를 대신 물어 줌.
 *
 * <p>검사(파이썬에 닿기 전): base64·PNG 머리, 두 장 모두 긴 변 124칸 이하(픽셀은 풀지 않고 머리에서 크기만), 같은 캔버스 크기.
 * <p>사용자당 진행 중 작업 1개(파이썬은 GPU로 한 번에 하나). 작업 번호는 만든 사람만 조회(남의 번호는 없는 것처럼 404).
 * 작업 표는 이 서버 메모리(1시간) — 다시 켜지면 진행 중 작업은 404 → 화면에서 다시 만들기.
 */
@Slf4j
@Service
public class InbetweenService {

    static final int MAX_SIDE = 124;                       // 학습 데이터 상한(ml/serve/gen.py MAX_SIDE와 같음)
    private static final Duration KEEP = Duration.ofHours(1);         // 파이썬 결과 보관(KEEP_SEC)과 같음
    private static final Duration ACTIVE_MAX = Duration.ofMinutes(10); // 상태를 안 물어도 이 뒤엔 잠금이 풀림
    private static final String RESERVING = "";                         // 작업 번호 받기 전 자리 잡기
    private static final Set<String> STATUSES = Set.of("queued", "running", "done", "failed");

    private record JobInfo(Long userId, int w, int h) {
    }

    private final InbetweenModelClient client;
    private final Cache<String, JobInfo> owners = Caffeine.newBuilder().maximumSize(10_000).expireAfterWrite(KEEP).build();
    private final Cache<Long, String> active = Caffeine.newBuilder().maximumSize(10_000).expireAfterWrite(ACTIVE_MAX).build();

    public InbetweenService(InbetweenModelClient client) {
        this.client = client;
    }

    public InbetweenJobResponse create(Long userId, InbetweenJobRequest req) {
        String a = strip(req.imageA());
        String c = strip(req.imageC());
        int[] sa = pngSize(a);
        int[] sc = pngSize(c);
        if (sa[0] != sc[0] || sa[1] != sc[1]) {
            throw new CustomException(ErrorCode.INBETWEEN_SIZE_MISMATCH);
        }
        reserve(userId);
        String jobId;
        try {
            jobId = client.createJob(a, c, req.candidate());
        } catch (RuntimeException e) {
            active.asMap().remove(userId, RESERVING);
            throw e;
        }
        owners.put(jobId, new JobInfo(userId, sa[0], sa[1]));
        active.put(userId, jobId);
        return InbetweenJobResponse.queued(jobId);
    }

    public InbetweenJobResponse get(Long userId, String jobId) {
        JobInfo info = jobId.matches("[0-9a-f]{32}") ? owners.getIfPresent(jobId) : null;
        if (info == null || !info.userId().equals(userId)) {
            throw new CustomException(ErrorCode.INBETWEEN_JOB_NOT_FOUND);
        }
        PyJob j;
        try {
            j = client.getJob(jobId);
        } catch (CustomException e) {
            if (e.getErrorCode() == ErrorCode.INBETWEEN_JOB_NOT_FOUND) {
                release(userId, jobId);
            }
            throw e;
        }
        if (j.status() == null || !STATUSES.contains(j.status())) {
            throw new CustomException(ErrorCode.AI_SUGGEST_FAILED);
        }
        return switch (j.status()) {
            case "queued" -> new InbetweenJobResponse(jobId, "queued", j.ahead() == null ? 0 : j.ahead(), null, null, null);
            case "running" -> new InbetweenJobResponse(jobId, "running", null, null, null, null);
            case "failed" -> {
                release(userId, jobId);
                log.warn("[AI] 중간 프레임 생성 실패 job={}: {}", jobId, j.error());
                yield new InbetweenJobResponse(jobId, "failed", null, null, null, null);
            }
            default -> {   // done — 모양이 어긋나면 화면에 이상한 프레임을 넣지 않게 막음
                release(userId, jobId);
                if (j.image() == null || j.image().isBlank()) {
                    throw new CustomException(ErrorCode.INBETWEEN_FAILED);
                }
                int[] s;
                try {
                    s = pngSize(j.image());
                } catch (CustomException e) {
                    throw new CustomException(ErrorCode.INBETWEEN_FAILED, e);
                }
                if (s[0] != info.w() || s[1] != info.h()) {
                    log.error("[AI] 중간 프레임 크기 불일치 job={}: {}×{} ≠ {}×{}", jobId, s[0], s[1], info.w(), info.h());
                    throw new CustomException(ErrorCode.INBETWEEN_FAILED);
                }
                yield new InbetweenJobResponse(jobId, "done", null, j.image(), j.model(), j.elapsedMs());
            }
        };
    }

    /** 사용자당 진행 중 1개. 앞 작업이 이미 끝났는데(화면을 닫아) 잠금만 남았으면 파이썬에 물어 풀어 줌 */
    private void reserve(Long userId) {
        String prev = active.asMap().putIfAbsent(userId, RESERVING);
        if (prev == null) {
            return;
        }
        if (RESERVING.equals(prev) || stillRunning(prev)) {
            throw new CustomException(ErrorCode.INBETWEEN_JOB_ACTIVE);
        }
        if (!active.asMap().replace(userId, prev, RESERVING)) {   // 그 사이 다른 요청이 자리를 잡음
            throw new CustomException(ErrorCode.INBETWEEN_JOB_ACTIVE);
        }
    }

    private boolean stillRunning(String jobId) {
        try {
            String st = client.getJob(jobId).status();
            return "queued".equals(st) || "running".equals(st);
        } catch (CustomException e) {
            if (e.getErrorCode() == ErrorCode.INBETWEEN_JOB_NOT_FOUND) {
                return false;
            }
            throw e;
        }
    }

    private void release(Long userId, String jobId) {
        active.asMap().remove(userId, jobId);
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
