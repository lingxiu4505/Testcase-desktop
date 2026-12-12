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
@ConditionalOnProperty(name = "tcm.ai.provider", havingValue = "openai")
public class OpenAiProvider extends AbstractHttpAiProvider {

    public OpenAiProvider(TcmProperties props) {
        super(props.ai().openai(), props.ai().timeoutSeconds());
    }

    @Override
    public String name() {
        return "openai";
    }

    @Override
    public String complete(String prompt) {
        Map<String, Object> body = Map.of(
                "model", config.model(),
                "temperature", 0.4,
                "messages", List.of(Map.of("role", "user", "content", prompt)));

        JsonNode res = call(() -> http.post()
                .uri("/chat/completions")
                .header("Authorization", "Bearer " + config.apiKey())
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(JsonNode.class));

        JsonNode text = res == null ? null : res.at("/choices/0/message/content");
        if (text == null || text.isMissingNode()) {
            throw AiException.badResponse("không có choices");
        }
        return text.asText();
    }
}
