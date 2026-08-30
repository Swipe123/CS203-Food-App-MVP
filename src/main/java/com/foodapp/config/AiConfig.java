package com.foodapp.config;

import com.foodapp.service.ai.ExplanationGenerator;
import com.foodapp.service.ai.OpenAiExplanationGenerator;
import com.foodapp.service.ai.RuleBasedExplanationGenerator;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Chooses the explanation backend at startup: the deterministic rule-based generator by
 * default, or the OpenAI-backed one when an API key is configured. Exactly one bean is ever
 * created, decided here rather than via conditional-bean annotations, to avoid any ambiguity
 * about which implementation is active.
 */
@Configuration
public class AiConfig {

    @Bean
    public ExplanationGenerator explanationGenerator(
            @Value("${app.ai.openai-api-key:}") String apiKey,
            @Value("${app.ai.openai-model:gpt-4o-mini}") String model) {
        if (apiKey == null || apiKey.isBlank()) {
            return new RuleBasedExplanationGenerator();
        }
        return new OpenAiExplanationGenerator(apiKey, model);
    }
}
