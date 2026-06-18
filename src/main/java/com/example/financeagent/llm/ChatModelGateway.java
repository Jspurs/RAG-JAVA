package com.example.financeagent.llm;

import com.example.financeagent.config.ChatGenerationSettings;

public interface ChatModelGateway {

    String generate(String systemPrompt, String userPrompt, ChatGenerationSettings settings);
}
