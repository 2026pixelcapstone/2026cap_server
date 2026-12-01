package com.expansion.server.global.config;

import com.expansion.server.global.response.ErrorResponseWriter;
import com.expansion.server.global.exception.ErrorCode;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ReadListener;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletInputStream;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

/**
 * 명암 제안(POST /api/ai/shade-suggest)·중간 프레임 작업 만들기(POST /api/ai/inbetween/jobs, 그림 2장)·AI 명암 후보 작업 만들기
 * (POST /api/ai/shade-gen/jobs, 그림 1장)·작업기 묻기·결과 올리기만 요청 본문 상한 — 큰 그림 폭탄 방어 첫 겹.
 *
 * <p>스프링은 JSON 본문에 기본 상한이 없어 거대한 본문을 통째로 메모리에 읽은 뒤에야 DTO 검사를 한다.
 * Content-Length가 크면 읽기 전에, 없거나 거짓이면(조각 전송) 읽는 도중 넘는 순간 413.
 * 컴포넌트 필터라 Spring Security 체인 뒤에서 돈다 → 비로그인 요청은 본문을 읽지 않고 401.
 */
@Component
public class ShadeBodyLimitFilter extends OncePerRequestFilter {

    static final String PATH = "/api/ai/shade-suggest";
    static final String INBETWEEN_PATH = "/api/ai/inbetween/jobs";
    static final String SHADE_GEN_PATH = "/api/ai/shade-gen/jobs";
    static final String CLAIM_PATH = "/api/ai/inbetween/worker/claim";   // 작업기 묻기(본문은 종류 목록뿐 — 같은 상한)
    static final int MAX_BODY = 300_000;   // 128×128 PNG base64는 최악도 약 9만 자
    static final int MAX_BODY_INBETWEEN = 500_000;   // 그림 2장

    /** 작업기 결과 올리기(그림 1장) — /api/ai/inbetween/worker/jobs/{id}/result */
    static final String WORKER_PREFIX = "/api/ai/inbetween/worker/jobs/";

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String uri = request.getRequestURI();
        return !("POST".equals(request.getMethod()) && (PATH.equals(uri) || INBETWEEN_PATH.equals(uri)
                || SHADE_GEN_PATH.equals(uri) || CLAIM_PATH.equals(uri)
                || (uri.startsWith(WORKER_PREFIX) && uri.endsWith("/result"))));
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        int max = INBETWEEN_PATH.equals(request.getRequestURI()) ? MAX_BODY_INBETWEEN : MAX_BODY;
        if (request.getContentLengthLong() > max) {
            tooLarge(response);
            return;
        }
        ByteArrayOutputStream buf = new ByteArrayOutputStream();
        try (InputStream in = request.getInputStream()) {
            byte[] chunk = new byte[8192];
            int n;
            while ((n = in.read(chunk)) != -1) {
                buf.write(chunk, 0, n);
                if (buf.size() > max) {
                    tooLarge(response);
                    return;
                }
            }
        }
        chain.doFilter(new CachedBodyRequest(request, buf.toByteArray()), response);
    }

    private void tooLarge(HttpServletResponse response) throws IOException {
        response.setHeader("Connection", "close");
        ErrorResponseWriter.write(response, ErrorCode.SHADE_BODY_TOO_LARGE);
    }

    /** 이미 읽은 본문(상한 이하)을 다시 읽을 수 있게 돌려주는 요청 */
    private static final class CachedBodyRequest extends HttpServletRequestWrapper {
        private final byte[] body;

        CachedBodyRequest(HttpServletRequest request, byte[] body) {
            super(request);
            this.body = body;
        }

        @Override
        public ServletInputStream getInputStream() {
            ByteArrayInputStream in = new ByteArrayInputStream(body);
            return new ServletInputStream() {
                @Override
                public int read() {
                    return in.read();
                }

                @Override
                public int read(byte[] b, int off, int len) {
                    return in.read(b, off, len);
                }

                @Override
                public boolean isFinished() {
                    return in.available() == 0;
                }

                @Override
                public boolean isReady() {
                    return true;
                }

                @Override
                public void setReadListener(ReadListener listener) {
                    throw new UnsupportedOperationException();
                }
            };
        }

        @Override
        public BufferedReader getReader() {
            return new BufferedReader(new InputStreamReader(getInputStream(), StandardCharsets.UTF_8));
        }

        @Override
        public int getContentLength() {
            return body.length;
        }

        @Override
        public long getContentLengthLong() {
            return body.length;
        }
    }
}
