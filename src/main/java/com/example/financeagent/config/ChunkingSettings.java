package com.example.financeagent.config;

public class ChunkingSettings {

    private final int targetSize;
    private final int overlap;
    private final int tableMaxSize;

    public ChunkingSettings(int targetSize, int overlap, int tableMaxSize) {
        this.targetSize = targetSize;
        this.overlap = overlap;
        this.tableMaxSize = tableMaxSize;
    }

    public int getTargetSize() {
        return targetSize;
    }

    public int getOverlap() {
        return overlap;
    }

    public int getTableMaxSize() {
        return tableMaxSize;
    }
}
