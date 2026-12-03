package com.expansion.server.domain.ai.client;

import com.expansion.server.global.exception.CustomException;
import com.expansion.server.global.exception.ErrorCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.ObjectMapper;

import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Gemini 멀티모달 API 호출 클라이언트 (색 팔레트 추천).
 *
 * <p>toss.enabled / r2.enabled 패턴과 동일: {@code gemini.enabled=false}(로컬 기본)이면 실제 API를
 * 호출하지 않고 <b>목킹 팔레트</b>를 반환한다. 키 발급 후 {@code GEMINI_ENABLED=true}+{@code GEMINI_API_KEY}를
 * 주입하면 실제 Gemini {@code generateContent}를 호출한다.
 *
 * <p>기능1(이미지 기반)·기능2(태그 기반)가 요청 파트만 다르고, 전송/파싱/스키마는 공유한다({@link #execute}).
 */
@Slf4j
@Component
public class GeminiClient {

    /** 추천 색 목표 개수(프롬프트·스키마로 요청). */
    private static final int PALETTE_SIZE = 8;
    /** 파싱 후 유효 hex 최소 개수 — LLM이 살짝 어긋나도(7개 등) 기능이 돌도록 유연하게 통과. */
    private static final int MIN_PALETTE_SIZE = 4;
    /** 컨셉 도우미(기능3)에서 뽑을 검색 키워드 개수 범위. */
    private static final int KEYWORDS_MIN = 3;
    private static final int KEYWORDS_MAX = 6;
    /** 유효 색상 형식(#RRGGBB). */
    private static final Pattern HEX = Pattern.compile("^#[0-9A-Fa-f]{6}$");

    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(5);
    // 늘리면 프론트 lib/axios.ts AI_TIMEOUT_MS(60초)도 함께 늘릴 것(브라우저가 먼저 끊지 않게)
    private static final Duration READ_TIMEOUT = Duration.ofSeconds(30);

    private final boolean enabled;
    private final String apiKey;
    private final String model;
    private final String baseUrl;
    private final ObjectMapper objectMapper;
    private final RestClient restClient;

    public GeminiClient(
            @Value("${gemini.enabled:false}") boolean enabled,
            @Value("${gemini.api-key:}") String apiKey,
            @Value("${gemini.model:gemini-flash-lite-latest}") String model,
            @Value("${gemini.base-url:https://generativelanguage.googleapis.com}") String baseUrl,
            ObjectMapper objectMapper) {
        this.enabled = enabled;
        this.apiKey = apiKey;
        this.model = model;
        this.baseUrl = baseUrl;
        this.objectMapper = objectMapper;
        // 외부 API 지연이 요청 스레드를 무한 점유하지 않도록 연결/응답 타임아웃을 명시한다.
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(CONNECT_TIMEOUT);
        factory.setReadTimeout(READ_TIMEOUT);
        this.restClient = RestClient.builder().requestFactory(factory).build();
    }

    // ── 기능1: 내 작업물 색 추천 (이미지 + 현재색 + 자연어) ──────────
    public List<String> suggestColors(String imageBase64, List<String> currentColors, String description) {
        if (!enabled) {
            log.info("[AI] gemini.enabled=false → 목킹 팔레트 반환(image)");
            return mockPalette();
        }
        Map<String, Object> textPart = Map.of("text", buildImagePrompt(currentColors, description));
        Map<String, Object> imagePart = Map.of(
                "inline_data", Map.of("mime_type", "image/png", "data", imageBase64));
        Map<String, Object> content = Map.of("parts", List.of(textPart, imagePart));
        return execute(content);
    }

    // ── 기능2: 태그로 색 찾기 (텍스트만, 이미지 없음) ─────────────────
    public List<String> suggestColorsByTags(List<String> tags) {
        if (!enabled) {
            log.info("[AI] gemini.enabled=false → 목킹 팔레트 반환(tags)");
            return mockPalette();
        }
        Map<String, Object> textPart = Map.of("text", buildTagPrompt(tags));
        Map<String, Object> content = Map.of("parts", List.of(textPart));
        return execute(content);
    }

    // ── 기능3: 컨셉 도우미 (자연어 → 색 + 검색 키워드, 한 번의 호출) ──
    public ConceptResult suggestConcept(String description) {
        if (!enabled) {
            log.info("[AI] gemini.enabled=false → 목킹 팔레트+키워드 반환(concept)");
            return new ConceptResult(mockPalette(), List.of("픽셀아트", "일러스트"));
        }
        Map<String, Object> textPart = Map.of("text", buildConceptPrompt(description));
        Map<String, Object> content = Map.of("parts", List.of(textPart));
        Map<?, ?> parsed = callGenerate(content, conceptGenerationConfig());
        return new ConceptResult(extractColors(parsed), extractKeywords(parsed));
    }

    /** 컨셉 도우미 결과 — 색 팔레트 + 관련 작품 검색에 쓸 키워드(우리 태그와 대조). */
    public record ConceptResult(List<String> colors, List<String> keywords) {}

    // ── 주간 챌린지 주제 생성 (C-2b, 텍스트만) ────────────────────────
    /**
     * 새 챌린지 주제 후보를 만든다. 기존 주제(최근 사용분 + 예정분)를 함께 보내 겹치지 않게 하고,
     * 다가올 달을 알려 계절감을 살린다. 검증(길이·금지어·중복)은 호출하는 쪽(ChallengeTopicService) 담당.
     * 실패 시 CustomException(AI_SUGGEST_FAILED) — 호출 쪽에서 잡아 로그만 남긴다.
     */
    public List<TopicIdea> suggestChallengeTopics(int count, List<String> recentTopics,
                                                  List<String> upcomingTopics, int month) {
        if (!enabled) {
            log.info("[AI] gemini.enabled=false → 목킹 챌린지 주제 반환");
            return mockTopics();
        }
        Map<String, Object> textPart = Map.of("text", buildTopicPrompt(count, recentTopics, upcomingTopics, month));
        Map<String, Object> content = Map.of("parts", List.of(textPart));
        Map<?, ?> parsed = callGenerate(content, topicGenerationConfig(count));
        return extractTopics(parsed);
    }

    /** 챌린지 주제 후보 — 주제(짧은 명사구) + 한 문장 설명 */
    public record TopicIdea(String topic, String description) {}

    // ── 목킹: 키 없이 구조·플로우 검증용 고정 팔레트 ──────────────────
    private List<String> mockPalette() {
        return List.of(
                "#2D5A3D", "#3E8E5A", "#A7D7A0", "#F2E9C4",
                "#E9A23B", "#C7572B", "#5B3A29", "#1A1A2E"
        );
    }

    /** 목킹 주제 — 로컬 검증용 고정 목록(이미 있는 건 DB 유니크로 건너뜀) */
    private List<TopicIdea> mockTopics() {
        return List.of(
                new TopicIdea("우주 정거장", "별 사이에 떠 있는 정거장을 그려 보세요."),
                new TopicIdea("고양이 카페", "고양이들이 있는 아늑한 카페를 그려 보세요."),
                new TopicIdea("눈 오는 마을", "눈이 소복이 쌓인 마을을 그려 보세요."),
                new TopicIdea("해적선", "바다를 누비는 해적선을 그려 보세요."),
                new TopicIdea("기계 공방", "톱니바퀴가 가득한 공방을 그려 보세요."),
                new TopicIdea("버섯 숲", "커다란 버섯이 자라는 숲을 그려 보세요."),
                new TopicIdea("등대지기", "등대를 지키는 사람을 그려 보세요."),
                new TopicIdea("과자 집", "과자로 만든 집을 그려 보세요.")
        );
    }

    // ── 공통 전송 + 색 파싱 (기능1·2 공유) ──────────────────────────
    private List<String> execute(Map<String, Object> content) {
        return extractColors(callGenerate(content, generationConfig()));
    }

    /**
     * 공통 전송 — content + generationConfig로 generateContent를 호출하고,
     * 응답의 candidates[0].content.parts[0].text(=JSON 문자열)를 Map으로 파싱해 돌려준다.
     * 어떤 기능이든 이 Map에서 필요한 필드(colors / keywords)만 꺼내 쓴다.
     */
    private Map<?, ?> callGenerate(Map<String, Object> content, Map<String, Object> generationConfig) {
        try {
            Map<String, Object> body = Map.of(
                    "contents", List.of(content),
                    "generationConfig", generationConfig);
            String url = baseUrl + "/v1beta/models/" + model + ":generateContent";

            Map<?, ?> resp = restClient.post()
                    .uri(url)
                    .header("x-goog-api-key", apiKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(Map.class);

            return extractJson(resp);
        } catch (CustomException e) {
            throw e;
        } catch (Exception e) {
            log.warn("[AI] Gemini 호출 실패: {}", e.getMessage());
            throw new CustomException(ErrorCode.AI_SUGGEST_FAILED, e);
        }
    }

    /** response_schema로 { "colors": [정확히 8개] } 형태를 강제(유효 JSON 유도). */
    private Map<String, Object> generationConfig() {
        Map<String, Object> schema = Map.of(
                "type", "OBJECT",
                "properties", Map.of("colors", Map.of(
                        "type", "ARRAY",
                        "minItems", PALETTE_SIZE,
                        "maxItems", PALETTE_SIZE,
                        "items", Map.of("type", "STRING"))),
                "required", List.of("colors"));
        return Map.of(
                "response_mime_type", "application/json",
                "response_schema", schema);
    }

    /** 기능3용 스키마 — { "colors": [8], "keywords": [3~6] }. */
    private Map<String, Object> conceptGenerationConfig() {
        Map<String, Object> schema = Map.of(
                "type", "OBJECT",
                "properties", Map.of(
                        "colors", Map.of(
                                "type", "ARRAY",
                                "minItems", PALETTE_SIZE,
                                "maxItems", PALETTE_SIZE,
                                "items", Map.of("type", "STRING")),
                        "keywords", Map.of(
                                "type", "ARRAY",
                                "minItems", KEYWORDS_MIN,
                                "maxItems", KEYWORDS_MAX,
                                "items", Map.of("type", "STRING"))),
                "required", List.of("colors", "keywords"));
        return Map.of(
                "response_mime_type", "application/json",
                "response_schema", schema);
    }

    /** 챌린지 주제용 스키마 — { "topics": [ {topic, description} × count ] } */
    private Map<String, Object> topicGenerationConfig(int count) {
        Map<String, Object> item = Map.of(
                "type", "OBJECT",
                "properties", Map.of(
                        "topic", Map.of("type", "STRING"),
                        "description", Map.of("type", "STRING")),
                "required", List.of("topic", "description"));
        Map<String, Object> schema = Map.of(
                "type", "OBJECT",
                "properties", Map.of("topics", Map.of(
                        "type", "ARRAY",
                        "minItems", count,
                        "maxItems", count,
                        "items", item)),
                "required", List.of("topics"));
        return Map.of(
                "response_mime_type", "application/json",
                "response_schema", schema);
    }

    private String buildTopicPrompt(int count, List<String> recentTopics, List<String> upcomingTopics, int month) {
        StringBuilder sb = new StringBuilder();
        sb.append("You create weekly drawing challenge topics for a Korean pixel art community.\n")
          .append("Create exactly ").append(count).append(" NEW topics.\n")
          .append("Rules:\n")
          .append("- Write in Korean. topic: a short noun phrase of 2 to 10 characters. ")
          .append("description: ONE short Korean sentence (under 40 characters) inviting people to draw it, ")
          .append("ending with '그려 보세요.'\n")
          .append("- Easy to draw as pixel art (a creature, object, place, or simple scene). Mix themes.\n")
          .append("- Family-friendly. No violence, gore, sexual content, politics, religion, real people, ")
          .append("brands, or copyrighted characters.\n")
          .append("- The topics will be used around month ").append(month)
          .append(" (Korea). Some (not all) may reflect that season.\n")
          .append("- Do NOT repeat or closely resemble any existing topic below.\n");
        if (!recentTopics.isEmpty()) {
            sb.append("Recently used topics: ").append(String.join(", ", recentTopics)).append("\n");
        }
        if (!upcomingTopics.isEmpty()) {
            sb.append("Already scheduled topics: ").append(String.join(", ", upcomingTopics)).append("\n");
        }
        return sb.toString();
    }

    private String buildImagePrompt(List<String> currentColors, String description) {
        StringBuilder sb = new StringBuilder();
        sb.append("You are a color palette assistant for pixel art. ")
          .append("Look at the image and suggest exactly ").append(PALETTE_SIZE)
          .append(" harmonious colors that complement the artwork (an extended palette). ");
        if (currentColors != null && !currentColors.isEmpty()) {
            sb.append("Colors already used: ").append(String.join(", ", currentColors)).append(". ");
        }
        if (isGrayscale(currentColors)) {
            // 흑백(밑그림) 그림이면 '쓴 색과 어울리는 색' = 회색만 돌아오던 문제 — 대상을 보고 실제 색을 제안하게
            sb.append("The artwork is still grayscale (uncolored). Identify what it depicts and suggest natural, ")
              .append("vivid colors to color it in (e.g. fur, skin, clothes, sky). Do NOT return only grays; ")
              .append("at most two colors may be neutral. ");
        }
        if (description != null && !description.isBlank()) {
            sb.append("Desired mood/concept: ").append(description).append(". ");
        }
        sb.append("Respond with hex colors in #RRGGBB format only.");
        return sb.toString();
    }

    /** 쓴 색이 모두 무채색(채도 낮음)인가 — 색이 없거나 형식이 다른 값은 판단에서 뺌 */
    static boolean isGrayscale(List<String> colors) {
        if (colors == null || colors.isEmpty()) return false;
        int counted = 0;
        for (String c : colors) {
            if (c == null || !c.matches("^#[0-9a-fA-F]{6}([0-9a-fA-F]{2})?$")) continue;
            int r = Integer.parseInt(c.substring(1, 3), 16);
            int g = Integer.parseInt(c.substring(3, 5), 16);
            int b = Integer.parseInt(c.substring(5, 7), 16);
            int max = Math.max(r, Math.max(g, b)), min = Math.min(r, Math.min(g, b));
            if (max - min > 24) return false;   // 눈에 띄는 색이 하나라도 있으면 흑백 아님
            counted++;
        }
        return counted > 0;
    }

    private String buildTagPrompt(List<String> tags) {
        return "You are a color palette assistant for pixel art. "
                + "Suggest exactly " + PALETTE_SIZE
                + " harmonious colors that fit these concepts/tags: " + String.join(", ", tags) + ". "
                + "Respond with hex colors in #RRGGBB format only.";
    }

    private String buildConceptPrompt(String description) {
        return "You are an assistant for a pixel art platform. "
                + "Given the user's concept description, do two things:\n"
                + "1) Suggest exactly " + PALETTE_SIZE
                + " harmonious colors (#RRGGBB) that fit the concept.\n"
                + "2) Extract " + KEYWORDS_MIN + " to " + KEYWORDS_MAX
                + " short search keywords describing the concept, so related artworks can be found by tag.\n"
                + "Keywords MUST be in Korean, each a short single noun (no sentences, no punctuation).\n"
                + "Concept: " + description;
    }

    /** Gemini 응답 봉투에서 본문 JSON(candidates[0].content.parts[0].text)을 Map으로 파싱. */
    private Map<?, ?> extractJson(Map<?, ?> resp) {
        List<?> candidates = (List<?>) resp.get("candidates");
        Map<?, ?> content = (Map<?, ?>) ((Map<?, ?>) candidates.get(0)).get("content");
        List<?> parts = (List<?>) content.get("parts");
        String text = (String) ((Map<?, ?>) parts.get(0)).get("text");
        return objectMapper.readValue(text, Map.class);
    }

    /**
     * 파싱된 본문 JSON에서 colors 추출.
     * 유효 hex(#RRGGBB)만 추리고, 최소 개수 미만이면 실패, 초과분은 목표 개수까지만 사용(완화 정책).
     */
    private List<String> extractColors(Map<?, ?> parsed) {
        try {
            Object rawColors = parsed.get("colors");
            if (!(rawColors instanceof List<?> list)) {
                throw new CustomException(ErrorCode.AI_SUGGEST_FAILED);
            }

            List<String> colors = new ArrayList<>();
            for (Object o : list) {
                if (o instanceof String s && HEX.matcher(s.trim()).matches()) {
                    colors.add(s.trim().toUpperCase());
                }
            }
            if (colors.size() < MIN_PALETTE_SIZE) {
                throw new CustomException(ErrorCode.AI_SUGGEST_FAILED);
            }
            return colors.size() > PALETTE_SIZE
                    ? new ArrayList<>(colors.subList(0, PALETTE_SIZE))
                    : colors;
        } catch (CustomException e) {
            throw e;
        } catch (Exception e) {
            log.warn("[AI] Gemini 응답 파싱 실패(colors): {}", e.getMessage());
            throw new CustomException(ErrorCode.AI_SUGGEST_FAILED, e);
        }
    }

    /** 파싱된 본문 JSON에서 topics 추출 — 형식이 어긋난 항목은 건너뜀(검증은 서비스에서) */
    private List<TopicIdea> extractTopics(Map<?, ?> parsed) {
        Object raw = parsed.get("topics");
        if (!(raw instanceof List<?> list)) {
            throw new CustomException(ErrorCode.AI_SUGGEST_FAILED);
        }
        List<TopicIdea> ideas = new ArrayList<>();
        for (Object o : list) {
            if (o instanceof Map<?, ?> m
                    && m.get("topic") instanceof String t
                    && m.get("description") instanceof String d) {
                ideas.add(new TopicIdea(t.trim(), d.trim()));
            }
        }
        return ideas;
    }

    /**
     * 파싱된 본문 JSON에서 keywords 추출(기능3). 태그 검색용이라 실패해도 색은 살리도록
     * 예외를 던지지 않고 빈 목록을 반환한다(관련 작품 없이 색만 제공).
     */
    private List<String> extractKeywords(Map<?, ?> parsed) {
        Object raw = parsed.get("keywords");
        if (!(raw instanceof List<?> list)) {
            return List.of();
        }
        LinkedHashSet<String> keywords = new LinkedHashSet<>();
        for (Object o : list) {
            if (o instanceof String s && !s.isBlank()) {
                keywords.add(s.trim());
            }
        }
        return new ArrayList<>(keywords);
    }
}
