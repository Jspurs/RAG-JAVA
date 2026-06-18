package com.example.financeagent.api;

import com.example.financeagent.domain.ChatRequest;
import com.example.financeagent.domain.ChatResponse;
import com.example.financeagent.runtime.FinanceAgentService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/v1/chat")
public class ChatController {

    private static final Logger log = LoggerFactory.getLogger(ChatController.class);

    private final FinanceAgentService financeAgentService;

    public ChatController(FinanceAgentService financeAgentService) {
        this.financeAgentService = financeAgentService;
    }

    @PostMapping
    public ChatResponse chat(@Valid @RequestBody ChatRequest request) {
        log.info(
                "Received chat request: threadId={}, queryLength={}",
                request.getThreadId(),
                request.getQuery() == null ? 0 : request.getQuery().length()
        );
        ChatResponse response = financeAgentService.chat(request);
        log.info(
                "Completed chat request: traceId={}, threadId={}, intent={}, metricAction={}, refused={}, needsClarification={}",
                response.getTraceId(),
                response.getThreadId(),
                response.getIntent(),
                response.getMetricAction(),
                response.isRefused(),
                response.isNeedsClarification()
        );
        return response;
    }
}
