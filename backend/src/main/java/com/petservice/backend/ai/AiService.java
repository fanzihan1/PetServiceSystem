package com.petservice.backend.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.petservice.backend.appointment.Appointment;
import com.petservice.backend.appointment.AppointmentRepository;
import com.petservice.backend.catalog.CatalogDtos;
import com.petservice.backend.catalog.CatalogService;
import com.petservice.backend.pet.Pet;
import com.petservice.backend.pet.PetRepository;
import com.petservice.backend.store.StoreDtos;
import com.petservice.backend.store.StoreService;
import com.petservice.backend.user.UserRepository;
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
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class AiService {
    private static final DateTimeFormatter CN_TIME_FMT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").withZone(StoreService.STORE_ZONE);

    private final CatalogService catalogService;
    private final StoreService storeService;
    private final PetRepository petRepository;
    private final AppointmentRepository appointmentRepository;
    private final UserRepository userRepository;
    private final ObjectMapper objectMapper;
    private final WebClient webClient;
    private final String apiKey;
    private final String apiUrl;
    private final String model;

    public AiService(
            CatalogService catalogService,
            StoreService storeService,
            PetRepository petRepository,
            AppointmentRepository appointmentRepository,
            UserRepository userRepository,
            ObjectMapper objectMapper,
            @Value("${deepseek.api-key:}") String apiKey,
            @Value("${deepseek.api-url:https://api.deepseek.com/chat/completions}") String apiUrl,
            @Value("${deepseek.model:deepseek-chat}") String model
    ) {
        this.catalogService = catalogService;
        this.storeService = storeService;
        this.petRepository = petRepository;
        this.appointmentRepository = appointmentRepository;
        this.userRepository = userRepository;
        this.objectMapper = objectMapper;
        this.apiKey = apiKey;
        this.apiUrl = apiUrl;
        this.model = model;
        this.webClient = WebClient.builder().build();
    }

    public void ensureConfigured() {
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException("DeepSeek API Key 未配置，请在 .env 中设置 DEEPSEEK_API_KEY");
        }
    }

    public String chat(Long userId, String question, List<AiDtos.ChatMessage> history) {
        String normalizedQuestion = normalize(question);
        ensureConfigured();
        String systemPrompt = buildSystemPrompt(userId);

        try {
            String answer = requestAnswer(systemPrompt, normalizedQuestion, history)
                    .timeout(Duration.ofSeconds(45))
                    .block();
            if (answer == null || answer.isBlank()) {
                throw new IllegalStateException("AI 管家未返回有效内容，请稍后重试");
            }
            return answer;
        } catch (IllegalStateException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new IllegalStateException("AI 管家服务暂时繁忙，请稍后再试");
        }
    }

    public Flux<String> chatStream(Long userId, String question, List<AiDtos.ChatMessage> history) {
        String normalizedQuestion = normalize(question);
        ensureConfigured();
        String systemPrompt = buildSystemPrompt(userId);

        return requestStream(systemPrompt, normalizedQuestion, history)
                .timeout(Duration.ofSeconds(45))
                .onErrorMap(ex -> ex instanceof IllegalStateException
                        ? ex
                        : new IllegalStateException("AI 管家服务暂时繁忙，请稍后再试"));
    }

    public String toJsonChunk(String text) {
        try {
            return objectMapper.writeValueAsString(Map.of("content", text));
        } catch (Exception ex) {
            return text;
        }
    }

    private Mono<String> requestAnswer(String systemPrompt, String question, List<AiDtos.ChatMessage> history) {
        return webClient.post()
                .uri(apiUrl)
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .header("Authorization", "Bearer " + apiKey)
                .bodyValue(buildRequestBody(systemPrompt, question, history, false))
                .exchangeToMono(response -> {
                    if (response.statusCode().isError()) {
                        return response.bodyToMono(String.class)
                                .defaultIfEmpty("")
                                .then(Mono.error(new IllegalStateException("DeepSeek 接口响应异常 (" + response.statusCode().value() + ")")));
                    }
                    return response.bodyToMono(String.class).map(this::extractAnswerText);
                });
    }

    private Flux<String> requestStream(String systemPrompt, String question, List<AiDtos.ChatMessage> history) {
        return webClient.post()
                .uri(apiUrl)
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.TEXT_EVENT_STREAM)
                .header("Authorization", "Bearer " + apiKey)
                .bodyValue(buildRequestBody(systemPrompt, question, history, true))
                .exchangeToFlux(response -> {
                    if (response.statusCode().isError()) {
                        return response.bodyToMono(String.class)
                                .defaultIfEmpty("")
                                .thenMany(Flux.error(new IllegalStateException("DeepSeek 接口响应异常 (" + response.statusCode().value() + ")")));
                    }
                    return parseStreamChunks(response.bodyToFlux(DataBuffer.class));
                });
    }

    private Flux<String> parseStreamChunks(Flux<DataBuffer> body) {
        StringBuilder buffer = new StringBuilder();
        ByteArrayOutputStream pendingBytes = new ByteArrayOutputStream(4);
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
            // CRITICAL FIX: use !data.isEmpty() instead of !data.isBlank() so standalone spaces and newlines are preserved!
            if (!data.isEmpty()) result.add(data);
        }
        return result;
    }

    private List<String> readTail(StringBuilder buffer) {
        String tail = buffer.toString();
        buffer.setLength(0);
        if (tail.isBlank()) return List.of();
        String data = extractStreamData(tail);
        return data.isEmpty() ? List.of() : List.of(data);
    }

    private String extractAnswerText(String body) {
        try {
            JsonNode root = objectMapper.readTree(body);
            return root.path("choices").path(0).path("message").path("content").asText("").trim();
        } catch (Exception ex) {
            throw new IllegalStateException("AI 管家服务暂时繁忙");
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

    private Map<String, Object> buildRequestBody(
            String systemPrompt,
            String question,
            List<AiDtos.ChatMessage> history,
            boolean stream
    ) {
        List<Map<String, String>> messages = new ArrayList<>();
        messages.add(message("system", systemPrompt));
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
                "temperature", 0.35,
                "max_tokens", 1200,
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

    private String buildSystemPrompt(Long userId) {
        return """
                你是“毛球管家”首席智能宠物护理管家，既可亲切专业地解答任何日常话题，更精通犬猫及各类伴侣动物（小宠、水族、鸟类、异宠）的科学洗护、造型建议、营养喂养、应激管理与健康常识。
                你同时掌握当前门店、护理项目以及当前登录用户的爱宠档案与预约动态。

                回答规范：
                - 使用温暖、清晰、条理分明的中文回答，适度使用 Markdown 列表或加粗提升可读性。
                - 涉及本平台服务、价格、时长、门店地址、营业时间、用户爱宠与预约信息时，严格依据下方【毛球管家实时业务数据】，绝不编造。
                - 如果用户询问自家宠物的洗护建议，请主动结合其爱宠的品种、年龄、体重和护理备注给出个性化贴心方案。
                - 医疗健康建议仅作日常护理参考，若宠物出现明显病症请提醒及时前往正规动物医院就诊。

                【毛球管家实时业务数据】
                """ + projectKnowledge(userId);
    }

    private String projectKnowledge(Long userId) {
        StringBuilder knowledge = new StringBuilder();
        knowledge.append("平台能力：在线浏览服务与门店、实时查询工位时段余位、一键预约、在线改期/取消、查看美容师护理小结与发表五星评价。\n");

        List<CatalogDtos.Response> services = catalogService.list();
        knowledge.append("\n当前上架护理项目：\n");
        for (CatalogDtos.Response service : services) {
            knowledge.append("- ")
                    .append(text(service.name()))
                    .append("（分类：").append(text(service.category())).append("）")
                    .append(" | 价格：¥").append(service.price())
                    .append(" | 时长：").append(service.durationMinutes()).append(" 分钟")
                    .append(service.popular() ? " | [热门项目]" : "")
                    .append(" | 说明：").append(text(service.description())).append("\n");
        }

        List<StoreDtos.Response> stores = storeService.list();
        knowledge.append("\n合作直营门店：\n");
        for (StoreDtos.Response store : stores) {
            knowledge.append("- ")
                    .append(text(store.name()))
                    .append(" | 营业时间：").append(text(store.businessHours()))
                    .append(" | 并行美容工位：").append(store.capacity()).append(" 个")
                    .append(" | 店长：").append(text(store.managerName()))
                    .append(" | 地址：").append(text(store.address()))
                    .append(" | 电话：").append(text(store.phone()))
                    .append(" | 评分：").append(store.rating())
                    .append(" | 当前余位状态：").append(text(store.slots()))
                    .append(" | 特色：").append(text(store.description())).append("\n");
        }

        if (userId != null) {
            userRepository.findById(userId).ifPresent(user ->
                    knowledge.append("\n当前登录宠主：").append(user.getFullName()).append("\n")
            );
            List<Pet> myPets = petRepository.findByOwnerIdOrderByCreatedAtAscIdAsc(userId);
            if (!myPets.isEmpty()) {
                knowledge.append("当前宠主的爱宠档案：\n");
                for (Pet pet : myPets) {
                    knowledge.append("- ").append(pet.getName())
                            .append("（").append(text(pet.getSpecies()))
                            .append(" / ").append(text(pet.getBreed()))
                            .append("，年龄：").append(formatAge(pet.getAgeYears(), pet.getAgeMonths()))
                            .append("，体重：").append(text(pet.getWeight()))
                            .append("，性别：").append(text(pet.getGender()))
                            .append(pet.isSterilized() ? "，已绝育" : "")
                            .append("） | 护理注意事项：").append(text(pet.getNotes())).append("\n");
                }
            }
            List<Appointment> myAppointments = appointmentRepository.findByUserIdOrderByScheduledAtDesc(userId);
            if (!myAppointments.isEmpty()) {
                knowledge.append("当前宠主最近预约记录（最多展示 5 条）：\n");
                myAppointments.stream().limit(5).forEach(appt -> {
                    knowledge.append("- [").append(appt.getStatus().name()).append("] ")
                            .append(CN_TIME_FMT.format(appt.getScheduledAt()))
                            .append(" | 爱宠：").append(appt.getPet().getName())
                            .append(" | 项目：").append(appt.getService().getName())
                            .append(" | 门店：").append(appt.getStoreName())
                            .append(" | 金额：¥").append(appt.getPrice());
                    if (appt.getGroomerNote() != null && !appt.getGroomerNote().isBlank()) {
                        knowledge.append(" | 美容师护理小结：").append(appt.getGroomerNote());
                    }
                    knowledge.append("\n");
                });
            }
        }
        return knowledge.toString();
    }

    private String formatAge(Integer years, Integer months) {
        if (years == null && months == null) return "未填写";
        StringBuilder sb = new StringBuilder();
        if (years != null && years > 0) sb.append(years).append("岁");
        if (months != null && months > 0) sb.append(months).append("个月");
        return sb.length() == 0 ? "幼宠（不满1岁）" : sb.toString();
    }

    private String text(String value) {
        return (value == null || value.isBlank()) ? "未填写" : value;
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
