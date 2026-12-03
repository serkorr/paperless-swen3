package com.swen3.genaiworker.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.Map;

@Service
public class BackendApiClient {

    private final RestClient restClient;
    private final String internalToken;

    public BackendApiClient(
            @Value("${backend.url}") String backendUrl,
            @Value("${genai.internal.token:}") String internalToken) {

        this.restClient = RestClient.builder()
                .baseUrl(backendUrl)
                .build();

        this.internalToken = internalToken;
    }

    public void saveSummary(Long documentId, String summary) {

        // Reject empty summaries.
        if (summary == null || summary.isBlank()) {
            throw new IllegalArgumentException("AI summary must not be empty");
        }

        // Do not send requests without a configured service token.
        if (internalToken == null || internalToken.isBlank()) {
            throw new IllegalStateException("GenAI internal token is not configured");
        }

        // Send the summary with the internal authentication token.
        restClient.put()
                .uri("/api/documents/{id}/summary", documentId)
                .header("X-Internal-Token", internalToken)
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("summary", summary))
                .retrieve()
                .toBodilessEntity();
    }
}
