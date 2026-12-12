package com.pharmaguard.api.client;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.pharmaguard.api.common.BusinessRuleException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

@Slf4j
@Service
public class AiClient {

    private final RestClient restClient;
    private final ObjectMapper objectMapper;
    private final String internalKey;
    private final boolean configured;

    public AiClient(
            RestClient.Builder builder,
            ObjectMapper objectMapper,
            @Value("${pharmaguard.ai.base-url}") String baseUrl,
            @Value("${pharmaguard.ai.internal-key:}") String internalKey
    ) {
        this.restClient = builder.baseUrl(baseUrl).build();
        this.objectMapper = objectMapper;
        this.internalKey = internalKey;
        this.configured = baseUrl != null && !baseUrl.isBlank();
    }

    public Map<String, Object> classify(String text) {
        return post("/v1/classify-adverse-event", Map.of("text", text));
    }

    public Map<String, Object> summarize(String narrative, int maxSentences) {
        return post("/v1/summarize-case", Map.of("narrative", narrative, "max_sentences", maxSentences));
    }

    public Map<String, Object> detectSignals(Map<String, Object> payload) {
        return post("/v1/detect-signals", payload);
    }

    public Map<String, Object> detectDuplicates(List<Map<String, Object>> cases, double threshold) {
        return post("/v1/detect-duplicates", Map.of("cases", cases, "threshold", threshold));
    }

    public Map<String, Object> trendAnalysis(List<Map<String, Object>> series, String metricName) {
        return post("/v1/trend-analysis", Map.of("series", series, "metric_name", metricName));
    }

    public Map<String, Object> prioritize(Map<String, Object> payload) {
        return post("/v1/prioritize-report", payload);
    }

    public Map<String, Object> post(String path, Object body) {
        if (!configured) {
            throw new BusinessRuleException("AI service is not configured");
        }
        try {
            RestClient.RequestBodySpec spec = restClient.post()
                    .uri(path)
                    .contentType(MediaType.APPLICATION_JSON);
            if (internalKey != null && !internalKey.isBlank()) {
                spec = spec.header("X-Internal-Key", internalKey);
            }
            Map<String, Object> response = spec.body(objectMapper.writeValueAsString(body))
                    .retrieve()
                    .body(new ParameterizedTypeReference<Map<String, Object>>() {
                    });
            return response == null ? Map.of() : response;
        } catch (HttpStatusCodeException ex) {
            log.warn("AI service returned {} for {}: {}", ex.getStatusCode(), path, ex.getResponseBodyAsString());
            throw new BusinessRuleException("AI service rejected the request (status " + ex.getStatusCode().value() + ")");
        } catch (ResourceAccessException ex) {
            log.warn("AI service unreachable at {}", path, ex);
            throw new BusinessRuleException("AI service is currently unreachable. No AI result was produced.");
        } catch (com.fasterxml.jackson.core.JsonProcessingException ex) {
            log.warn("Unable to encode AI request for {}", path, ex);
            throw new BusinessRuleException("AI request could not be encoded");
        }
    }

    public boolean isConfigured() {
        return configured;
    }
}
