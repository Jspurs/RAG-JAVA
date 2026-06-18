package com.example.financeagent.runtime;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class InMemorySessionStore implements SessionStore {

    private final Map<String, SessionState> states = new ConcurrentHashMap<String, SessionState>();
    private final int ttlSeconds;
    private final int maxMessages;

    public InMemorySessionStore(int ttlSeconds, int maxMessages) {
        this.ttlSeconds = ttlSeconds;
        this.maxMessages = maxMessages;
    }

    @Override
    public List<SessionMessage> getMessages(String threadId) {
        SessionState state = states.get(threadId);
        if (state == null) {
            return Collections.emptyList();
        }
        if (Instant.now().isAfter(state.updatedAt.plusSeconds(ttlSeconds))) {
            states.remove(threadId);
            return Collections.emptyList();
        }
        return new ArrayList<SessionMessage>(state.messages);
    }

    @Override
    public void append(String threadId, String role, String content) {
        SessionState state = states.computeIfAbsent(threadId, key -> new SessionState());
        state.messages.addLast(new SessionMessage(role, content));
        while (state.messages.size() > maxMessages) {
            state.messages.removeFirst();
        }
        state.updatedAt = Instant.now();
    }

    private static class SessionState {
        private final Deque<SessionMessage> messages = new LinkedList<SessionMessage>();
        private Instant updatedAt = Instant.now();
    }
}
