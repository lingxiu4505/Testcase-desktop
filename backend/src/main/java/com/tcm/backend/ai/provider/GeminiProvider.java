package com.tcm.backend.ai.provider;

import com.fasterxml.jackson.databind.JsonNode;
import com.tcm.backend.ai.AiException;
import com.tcm.backend.config.TcmProperties;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Component
@ConditionalOnProperty(name = "tcm.ai.provider", havingValue = "gemini", matchIfMissing = true)
public class GeminiProvider extends AbstractHttpAiProvider {

    public GeminiProvider(TcmProperties props) {
        super(props.ai().gemini(), props.ai().timeoutSeconds());
    }

    @Override
    public String name() {
        return "gemini";
    }

    @Override
    public String complete(String prompt) {
        Map<String, Object> body = Map.of(
                "contents", List.of(Map.of("parts", List.of(Map.of("text", prompt)))),
                "generationConfig", Map.of("responseMimeType", "application/json", "temperature", 0.4));

        JsonNode res = call(() -> http.post()
                .uri("/models/{model}:generateContent", config.model())
                .header("x-goog-api-key", config.apiKey())
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(JsonNode.class));

        JsonNode text = res == null ? null : res.at("/candidates/0/content/parts/0/text");
        if (text == null || text.isMissingNode()) {
            throw AiException.badResponse("không có candidates");
        }
        return text.asText();
    }
}
