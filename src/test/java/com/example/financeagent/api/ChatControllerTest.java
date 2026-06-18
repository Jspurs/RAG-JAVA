package com.example.financeagent.api;

import com.example.financeagent.domain.ChatRequest;
import com.example.financeagent.domain.ChatResponse;
import com.example.financeagent.domain.IntentType;
import com.example.financeagent.runtime.FinanceAgentService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ChatController.class)
class ChatControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private FinanceAgentService financeAgentService;

    @Test
    void chatEndpointDelegatesToService() throws Exception {
        ChatResponse response = new ChatResponse();
        response.setThreadId("thread-1");
        response.setTraceId("trace-1");
        response.setIntent(IntentType.POLICY_FLOW);
        response.setAnswer("ok");
        when(financeAgentService.chat(any(ChatRequest.class))).thenReturn(response);

        mockMvc.perform(post("/v1/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ChatRequest("hello", "thread-1"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.threadId").value("thread-1"))
                .andExpect(jsonPath("$.traceId").value("trace-1"))
                .andExpect(jsonPath("$.intent").value("POLICY_FLOW"))
                .andExpect(jsonPath("$.answer").value("ok"));

        ArgumentCaptor<ChatRequest> captor = ArgumentCaptor.forClass(ChatRequest.class);
        verify(financeAgentService).chat(captor.capture());
        assertEquals("hello", captor.getValue().getQuery());
        assertEquals("thread-1", captor.getValue().getThreadId());
    }

    @Test
    void chatEndpointRejectsBlankQuery() throws Exception {
        mockMvc.perform(post("/v1/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"query\":\"   \"}"))
                .andExpect(status().isBadRequest());
    }
}
