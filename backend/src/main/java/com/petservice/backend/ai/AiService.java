package com.petservice.backend.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.petservice.backend.catalog.CatalogDtos;
import com.petservice.backend.catalog.CatalogService;
import com.petservice.backend.store.StoreDtos;
import com.petservice.backend.store.StoreService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.core.io.buffer.DataBufferUtils;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.ArrayList;

@Service
public class AiService {
    private final CatalogService catalogService;
    private final StoreService storeService;
    private final ObjectMapper objectMapper;
    private final WebClient webClient;
    private final String apiKey;
    private final String apiUrl;
    private final String model;

    public AiService(
            CatalogService catalogService,
            StoreService storeService,
            ObjectMapper objectMapper,
            @Value("${deepseek.api-key:}") String apiKey,
            @Value("${deepseek.api-url:https://api.deepseek.com/chat/completions}") String apiUrl,
            @Value("${deepseek.model:deepseek-chat}") String model
    ) {
        this.catalogService = catalogService;
        this.storeService = storeService;
        this.objectMapper = objectMapper;
        this.apiKey = apiKey;
        this.apiUrl = apiUrl;
        this.model = model;
        this.webClient = WebClient.builder().build();
    }

    public String chat(String question, List<AiDtos.ChatMessage> history) {
        String normalizedQuestion = normalize(question);
        ensureConfigured();

        try {
            String answer = requestAnswer(normalizedQuestion, history)
                    .timeout(Duration.ofSeconds(35))
                    .block();
            if (answer == null || answer.isBlank()) {
                throw new IllegalStateException("DeepSeek 未返回有效回答");
            }
            return answer;
        } catch (IllegalStateException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new IllegalStateException("DeepSeek 服务暂时不可用");
        }
    }

    public Flux<String> chatStream(String question, List<AiDtos.ChatMessage> history) {
        String normalizedQuestion = normalize(question);
        ensureConfigured();

        return requestStream(normalizedQuestion, history)
                .timeout(Duration.ofSeconds(35))
                .onErrorMap(ex -> ex instanceof IllegalStateException
                        ? ex
                        : new IllegalStateException("DeepSeek 服务暂时不可用"));
    }

    private Mono<String> requestAnswer(String question, List<AiDtos.ChatMessage> history) {
        return webClient.post()
                .uri(apiUrl)
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .header("Authorization", "Bearer " + apiKey)
                .bodyValue(buildRequestBody(question, history, false))
                .exchangeToMono(response -> {
                    if (response.statusCode().isError()) {
                        return response.bodyToMono(String.class)
                                .defaultIfEmpty("")
                                .then(Mono.error(new IllegalStateException("DeepSeek 服务暂时不可用")));
                    }
                    return response.bodyToMono(String.class).map(this::extractAnswerText);
                });
    }

    private Flux<String> requestStream(String question, List<AiDtos.ChatMessage> history) {
        return webClient.post()
                .uri(apiUrl)
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.TEXT_EVENT_STREAM)
                .header("Authorization", "Bearer " + apiKey)
                .bodyValue(buildRequestBody(question, history, true))
                .exchangeToFlux(response -> {
                    if (response.statusCode().isError()) {
                        return response.bodyToMono(String.class)
                                .defaultIfEmpty("")
                                .thenMany(Flux.error(new IllegalStateException("DeepSeek 服务暂时不可用")));
                    }
                    return parseStreamChunks(response.bodyToFlux(DataBuffer.class));
                });
    }

    private Flux<String> parseStreamChunks(Flux<DataBuffer> body) {
        StringBuilder buffer = new StringBuilder();
        ByteArrayOutputStream pendingBytes = new ByteArrayOutputStream(3);
        return body
                .map(dataBuffer -> {
                    try {
                        String chunk = decodeUtf8(dataBuffer, pendingBytes);
                        return readFrames(buffer, chunk);
                    } finally {
                        DataBufferUtils.release(dataBuffer);
                    }
                })
                .concatMapIterable(frames -> frames)
                .concatWith(Flux.defer(() -> Flux.fromIterable(readTail(buffer))));
    }

    private String decodeUtf8(DataBuffer dataBuffer, ByteArrayOutputStream pendingBytes) {
        byte[] incoming = new byte[dataBuffer.readableByteCount()];
        dataBuffer.read(incoming);
        pendingBytes.writeBytes(incoming);

        byte[] bytes = pendingBytes.toByteArray();
        int safeLength = utf8SafeLength(bytes);
        String decoded = new String(bytes, 0, safeLength, StandardCharsets.UTF_8);
        pendingBytes.reset();
        if (safeLength < bytes.length) {
            pendingBytes.write(bytes, safeLength, bytes.length - safeLength);
        }
        return decoded;
    }

    private int utf8SafeLength(byte[] bytes) {
        int last = bytes.length - 1;
        int continuationCount = 0;
        while (last - continuationCount >= 0
                && (bytes[last - continuationCount] & 0xc0) == 0x80) {
            continuationCount++;
        }
        if (last < 0 || last - continuationCount < 0) return bytes.length;

        int lead = bytes[last - continuationCount] & 0xff;
        int expectedCount = lead >= 0xf0 ? 3 : lead >= 0xe0 ? 2 : lead >= 0xc0 ? 1 : 0;
        return expectedCount > continuationCount
                ? last - continuationCount
                : bytes.length;
    }

    private List<String> readFrames(StringBuilder buffer, String chunk) {
        buffer.append(chunk.replace("\r\n", "\n"));
        List<String> result = new ArrayList<>();
        int boundary;
        while ((boundary = buffer.indexOf("\n\n")) >= 0) {
            String frame = buffer.substring(0, boundary);
            buffer.delete(0, boundary + 2);
            String data = extractStreamData(frame);
            if (!data.isBlank()) result.add(data);
        }
        return result;
    }

    private List<String> readTail(StringBuilder buffer) {
        String tail = buffer.toString().trim();
        buffer.setLength(0);
        if (tail.isBlank()) return List.of();
        String data = extractStreamData(tail);
        return data.isBlank() ? List.of() : List.of(data);
    }

    private String extractAnswerText(String body) {
        try {
            JsonNode root = objectMapper.readTree(body);
            return root.path("choices").path(0).path("message").path("content").asText("").trim();
        } catch (Exception ex) {
            throw new IllegalStateException("DeepSeek 服务暂时不可用");
        }
    }

    private String extractStreamData(String frame) {
        StringBuilder payload = new StringBuilder();
        for (String line : frame.split("\n")) {
            String trimmed = line.trim();
            if (trimmed.startsWith("data:")) {
                payload.append(trimmed.substring(5).trim());
            }
        }
        String data = payload.length() == 0 ? frame.trim() : payload.toString().trim();
        if (data.isBlank() || "[DONE]".equals(data)) {
            return "";
        }
        if (data.startsWith("{")) {
            return extractChunk(data);
        }
        return data;
    }

    private Map<String, String> message(String role, String content) {
        Map<String, String> item = new LinkedHashMap<>();
        item.put("role", role);
        item.put("content", content == null ? "" : content);
        return item;
    }

    private Map<String, Object> buildRequestBody(String question, List<AiDtos.ChatMessage> history, boolean stream) {
        List<Map<String, String>> messages = new ArrayList<>();
        messages.add(message("system", buildSystemPrompt()));
        if (history != null) {
            history.stream()
                    .filter(item -> "user".equals(item.role()) || "assistant".equals(item.role()))
                    .limit(20)
                    .forEach(item -> messages.add(message(item.role(), item.content())));
        }
        messages.add(message("user", question));
        return Map.of(
                "model", model,
                "stream", stream,
                "temperature", 0.3,
                "max_tokens", 900,
                "messages", messages
        );
    }

    private String normalize(String question) {
        String normalized = question == null ? "" : question.trim();
        if (normalized.isBlank()) {
            throw new IllegalArgumentException("请输入问题");
        }
        return normalized;
    }

    private void ensureConfigured() {
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException("DeepSeek API Key 未配置");
        }
    }

    private String buildSystemPrompt() {
        return """
                你是“毛球管家”的 AI 助手，可以回答用户提出的任何问题，不限主题。
                你在动物、宠物、宠物护理、喂养、健康常识、行为训练、美容洗护、鱼类、鸟类、水族、爬宠等话题上尤其专业，
                同时也熟悉当前项目“毛球管家”的功能、服务项目、门店信息、预约流程、价格和时长。

                回答规则：
                - 使用简洁中文回答。
                - 与宠物或动物无关的问题也正常回答，不要拒绝，不要提示“不在知识范围”。
                - 项目信息必须基于下面的“毛球管家项目知识”，不要编造不存在的营业时间、门店、价格或服务。
                - 如果项目知识里没有明确营业时间，就说明“项目当前没有配置明确营业时间”，并建议查看门店信息或联系客服。
                - 宠物健康建议仅作日常护理参考，遇到异常症状建议及时咨询兽医。

                毛球管家项目知识：
                """ + projectKnowledge();
    }

    private String projectKnowledge() {
        StringBuilder knowledge = new StringBuilder();
        knowledge.append("平台定位：毛球管家是宠物美容护理预约系统，提供服务浏览、门店查看、登录预约、宠物档案、个人资料和后台管理能力。\n");
        knowledge.append("预约流程：用户登录后进入“我的预约”，选择宠物、服务项目、门店和时间后提交预约。\n");
        knowledge.append("服务保障：首页展示专业美容师、全程可视、会员专属档案；护理过程强调透明价格和专属护理档案。\n");
        knowledge.append("营业时间：项目当前没有配置明确营业时间。\n");

        List<CatalogDtos.Response> services = catalogService.list();
        knowledge.append("服务项目：\n");
        for (CatalogDtos.Response service : services) {
            knowledge.append("- ")
                    .append(text(service.name())).append("，类别：").append(text(service.category()))
                    .append("，价格：").append(service.price() == null ? "未配置" : service.price()).append(" 元")
                    .append("，时长：").append(service.durationMinutes() == null ? "未配置" : service.durationMinutes()).append(" 分钟")
                    .append("，说明：").append(text(service.description())).append("\n");
        }

        List<StoreDtos.Response> stores = storeService.list();
        knowledge.append("门店信息：\n");
        for (StoreDtos.Response store : stores) {
            knowledge.append("- ")
                    .append(text(store.name())).append("，地址：").append(text(store.address()))
                    .append("，电话：").append(text(store.phone()))
                    .append("，距离：").append(text(store.distance()))
                    .append("，评分：").append(store.rating() == null ? "未配置" : store.rating())
                    .append("，余位：").append(text(store.slots())).append("\n");
        }
        return knowledge.toString();
    }

    private String text(String value) {
        return (value == null || value.isBlank()) ? "未配置" : value;
    }

    private String extractChunk(String payload) {
        try {
            JsonNode root = objectMapper.readTree(payload);
            JsonNode content = root.path("choices").path(0).path("delta").path("content");
            return content.isMissingNode() || content.isNull() ? "" : content.asText("");
        } catch (Exception ex) {
            return "";
        }
    }
}
