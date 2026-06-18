package com.example.financeagent.api;

import com.example.financeagent.domain.IngestRequest;
import com.example.financeagent.domain.IngestResponse;
import com.example.financeagent.domain.KnowledgeDomain;
import com.example.financeagent.ingestion.KnowledgeIngestionService;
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

@WebMvcTest(KnowledgeController.class)
class KnowledgeControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private KnowledgeIngestionService knowledgeIngestionService;

    @Test
    void ingestEndpointDelegatesToService() throws Exception {
        IngestResponse response = new IngestResponse("doc-1", 3, KnowledgeDomain.POLICY_FLOW, "indexed", "done");
        when(knowledgeIngestionService.ingest(any(IngestRequest.class))).thenReturn(response);

        IngestRequest request = new IngestRequest("policy.md", KnowledgeDomain.POLICY_FLOW, "# title");
        mockMvc.perform(post("/v1/knowledge/ingest")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.documentId").value("doc-1"))
                .andExpect(jsonPath("$.chunkCount").value(3))
                .andExpect(jsonPath("$.domain").value("POLICY_FLOW"))
                .andExpect(jsonPath("$.status").value("indexed"));

        ArgumentCaptor<IngestRequest> captor = ArgumentCaptor.forClass(IngestRequest.class);
        verify(knowledgeIngestionService).ingest(captor.capture());
        assertEquals("policy.md", captor.getValue().getFilename());
        assertEquals(KnowledgeDomain.POLICY_FLOW, captor.getValue().getDomain());
    }

    @Test
    void ingestEndpointRejectsInvalidPayload() throws Exception {
        mockMvc.perform(post("/v1/knowledge/ingest")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"filename\":\"\",\"content\":\"\"}"))
                .andExpect(status().isBadRequest());
    }
}
