package com.swen3.genaiworker.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.Map;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Service
public class GeminiService {

    private final String apiKey;

    public GeminiService(@Value("${gemini.api.key:}") String apiKey) {
        this.apiKey = apiKey;
    }

    public String generateSummary(String extractedText) {

        // Validate the API key and OCR text before sending a request.
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException("Gemini API key is not configured");
        }

        if (extractedText == null || extractedText.isBlank()) {
            throw new IllegalArgumentException("OCR text cannot be empty");
        }

        // Ask Gemini to summarize the extracted document text.
        String prompt = "Summarize the following document clearly and concisely:\n\n"
                + extractedText;

        Map<String, Object> requestBody = Map.of(
                "contents", new Object[]{
                        Map.of("parts", new Object[]{
                                Map.of("text", prompt)
                        })
                }
        );

        // Receive the JSON response from Gemini.
        String response = RestClient.create()
                .post()
                .uri("https://generativelanguage.googleapis.com/v1beta/models/gemini-3-flash-preview:generateContent")
                .header("x-goog-api-key", apiKey)
                .contentType(MediaType.APPLICATION_JSON)
                .body(requestBody)
                .retrieve()
                .body(String.class);

        try {
            // Extract the generated summary from the Gemini response.
            JsonNode root = new ObjectMapper().readTree(response);

            String summary = root.path("candidates")
                    .path(0)
                    .path("content")
                    .path("parts")
                    .path(0)
                    .path("text")
                    .asString();

            if (summary.isBlank()) {
                throw new IllegalStateException("Gemini returned an empty summary");
            }

            return summary;

        } catch (tools.jackson.core.JacksonException e) {
            throw new IllegalStateException("Failed to parse Gemini response", e);
        }
    }
}
