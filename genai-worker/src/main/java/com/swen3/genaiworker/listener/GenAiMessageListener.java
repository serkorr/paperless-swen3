package com.swen3.genaiworker.listener;

import com.swen3.genaiworker.config.RabbitMqConfig;
import com.swen3.genaiworker.service.BackendApiClient;
import com.swen3.genaiworker.service.GeminiService;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

@Component
public class GenAiMessageListener {

    private static final Logger log =
            LoggerFactory.getLogger(GenAiMessageListener.class);

    private final GeminiService geminiService;
    private final BackendApiClient backendApiClient;
    private final RabbitTemplate rabbitTemplate;

    public GenAiMessageListener(
            GeminiService geminiService,
            BackendApiClient backendApiClient,
            RabbitTemplate rabbitTemplate) {

        this.geminiService = geminiService;
        this.backendApiClient = backendApiClient;
        this.rabbitTemplate = rabbitTemplate;
    }

    @RabbitListener(queues = RabbitMqConfig.GENAI_QUEUE)
    public void processDocument(String message) {

        Long documentId = null;

        try {
            // Extract the document ID and OCR text from the message.
            String[] parts = message.split(":", 2);

            if (parts.length != 2
                    || parts[0].isBlank()
                    || parts[1].isBlank()) {
                throw new IllegalArgumentException(
                        "Invalid GenAI message format"
                );
            }

            documentId = Long.parseLong(parts[0]);
            String extractedText = parts[1];

            log.info(
                    "Starting AI summarization for document ID: {}",
                    documentId
            );

            // Generate a summary using Gemini.
            String summary = geminiService.generateSummary(extractedText);

            log.info(
                    "AI summary generated for document ID: {}",
                    documentId
            );

            // Save the generated summary through the Backend REST API.
            backendApiClient.saveSummary(documentId, summary);

            log.info(
                    "AI summary saved successfully for document ID: {}",
                    documentId
            );

        } catch (Exception exception) {

            // Log the failure without exposing document content.
            log.error(
                    "GenAI processing failed for document ID: {}. Error type: {}",
                    documentId,
                    exception.getClass().getSimpleName()
            );

            // Preserve the original message for later investigation or retry.
            rabbitTemplate.convertAndSend(
                    "",
                    RabbitMqConfig.GENAI_FAILED_QUEUE,
                    message
            );

            log.warn(
                    "GenAI message moved to the failed queue for document ID: {}",
                    documentId
            );
        }
    }
}
