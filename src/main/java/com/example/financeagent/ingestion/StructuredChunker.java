package com.example.financeagent.ingestion;

import com.example.financeagent.domain.ChunkRecord;
import com.example.financeagent.domain.ChunkType;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public class StructuredChunker {

    public List<ChunkRecord> chunk(String content, ChunkContext context) {
        String[] lines = content.split("\\r?\\n");
        List<ChunkRecord> chunks = new ArrayList<ChunkRecord>();
        List<String> titleStack = new ArrayList<String>();
        List<String> buffer = new ArrayList<String>();
        ChunkType chunkType = ChunkType.PARAGRAPH;
        int chunkIndex = 0;

        for (String line : lines) {
            String stripped = line.trim();
            if (stripped.startsWith("#")) {
                chunkIndex = flush(chunks, context, titleStack, buffer, chunkType, chunkIndex);
                chunkType = ChunkType.PARAGRAPH;
                int level = stripped.length() - stripped.replaceFirst("^#+", "").length();
                String title = stripped.replaceFirst("^#+", "").trim();
                while (titleStack.size() >= level && !titleStack.isEmpty()) {
                    titleStack.remove(titleStack.size() - 1);
                }
                titleStack.add(title);
                continue;
            }

            if (stripped.startsWith("|") && stripped.endsWith("|")) {
                if (!buffer.isEmpty() && chunkType != ChunkType.TABLE) {
                    chunkIndex = flush(chunks, context, titleStack, buffer, chunkType, chunkIndex);
                }
                chunkType = ChunkType.TABLE;
            } else if (stripped.contains("公式")) {
                if (!buffer.isEmpty()) {
                    chunkIndex = flush(chunks, context, titleStack, buffer, chunkType, chunkIndex);
                }
                chunkType = ChunkType.FORMULA;
            }

            buffer.add(line);
            int limit = chunkType == ChunkType.TABLE
                    ? context.getSettings().getTableMaxSize()
                    : context.getSettings().getTargetSize();
            if (String.join("\n", buffer).length() >= limit) {
                chunkIndex = flush(chunks, context, titleStack, buffer, chunkType, chunkIndex);
                chunkType = ChunkType.PARAGRAPH;
            }
        }

        flush(chunks, context, titleStack, buffer, chunkType, chunkIndex);
        return chunks;
    }

    private int flush(
            List<ChunkRecord> chunks,
            ChunkContext context,
            List<String> titleStack,
            List<String> buffer,
            ChunkType chunkType,
            int chunkIndex
    ) {
        String text = String.join("\n", buffer).trim();
        buffer.clear();
        if (text.isEmpty()) {
            return chunkIndex;
        }
        String snippet = text.length() > 240 ? text.substring(0, 240) : text;
        chunks.add(new ChunkRecord(
                context.getDocumentId() + "-" + chunkIndex,
                context.getDocumentId(),
                context.getFilename(),
                context.getDomain(),
                chunkType,
                text,
                titleStack,
                snippet,
                extractKeywords(text)
        ));
        return chunkIndex + 1;
    }

    private List<String> extractKeywords(String text) {
        Set<String> candidates = new LinkedHashSet<String>(Arrays.asList(
                "报销", "差旅", "流程", "指标", "公式", "审批", "住宿", "毛利率", "预算"
        ));
        List<String> keywords = new ArrayList<String>();
        for (String candidate : candidates) {
            if (text.contains(candidate)) {
                keywords.add(candidate);
            }
        }
        return keywords;
    }
}
