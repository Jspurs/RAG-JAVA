package com.example.financeagent;

import com.example.financeagent.config.ChunkingSettings;
import com.example.financeagent.domain.ChunkRecord;
import com.example.financeagent.domain.ChunkType;
import com.example.financeagent.domain.KnowledgeDomain;
import com.example.financeagent.ingestion.ChunkContext;
import com.example.financeagent.ingestion.StructuredChunker;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StructuredChunkerTest {

    @Test
    void keepsMarkdownTableAsTableChunk() {
        String content = "# 差旅制度\n## 住宿标准\n| 城市 | 金额 |\n| --- | --- |\n| 上海 | 500 |\n超标部分由员工自理。";
        StructuredChunker chunker = new StructuredChunker();

        List<ChunkRecord> chunks = chunker.chunk(
                content,
                new ChunkContext(KnowledgeDomain.POLICY_FLOW, "doc-1", "01_差旅制度.md", new ChunkingSettings(500, 80, 800))
        );

        assertTrue(chunks.stream().anyMatch(chunk -> chunk.getChunkType() == ChunkType.TABLE));
    }
}
