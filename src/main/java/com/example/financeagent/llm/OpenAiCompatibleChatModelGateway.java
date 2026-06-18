package com.example.financeagent.llm;

import com.example.financeagent.config.ChatGenerationSettings;
import com.example.financeagent.config.FinanceAgentProperties;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.SystemMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.model.chat.request.ChatRequest;
import dev.langchain4j.model.chat.response.ChatResponse;
import dev.langchain4j.model.openai.OpenAiChatModel;

import java.time.Duration;
import java.util.Arrays;

public class OpenAiCompatibleChatModelGateway implements ChatModelGateway {

    private final FinanceAgentProperties properties;

    public OpenAiCompatibleChatModelGateway(FinanceAgentProperties properties) {
        this.properties = properties;
    }

    @Override
    public String generate(String systemPrompt, String userPrompt, ChatGenerationSettings settings) {
        OpenAiChatModel model = OpenAiChatModel.builder()
                .baseUrl(properties.getLlmBaseUrl())
                .apiKey(properties.getLlmApiKey())
                .modelName(properties.getLlmChatModel())
                .temperature(settings.getTemperature())
                .topP(settings.getTopP())
                .presencePenalty(settings.getPresencePenalty())
                .maxTokens(settings.getMaxTokens())
                .stop(settings.getStopSequences())
                .timeout(Duration.ofSeconds(60))
                .maxRetries(2)
                .build();

        ChatRequest request = ChatRequest.builder()
                .messages(Arrays.<ChatMessage>asList(
                        SystemMessage.from(systemPrompt),
                        UserMessage.from(userPrompt)
                ))
                .build();

        ChatResponse response = model.chat(request);
        return response.aiMessage().text();
    }
}
