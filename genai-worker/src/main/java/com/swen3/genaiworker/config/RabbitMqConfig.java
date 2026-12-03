package com.swen3.genaiworker.config;

import org.springframework.amqp.core.Queue;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMqConfig {

    public static final String GENAI_QUEUE = "paperless.genai.queue";

    public static final String GENAI_FAILED_QUEUE =
            "paperless.genai.failed.queue";

    // Queue for documents waiting for AI summarization.
    @Bean
    public Queue genAiQueue() {
        return new Queue(GENAI_QUEUE, true);
    }

    // Queue for messages that could not be processed successfully.
    @Bean
    public Queue genAiFailedQueue() {
        return new Queue(GENAI_FAILED_QUEUE, true);
    }
}
