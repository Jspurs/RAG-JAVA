package com.example.financeagent.runtime;

import java.util.List;

public interface SessionStore {

    List<SessionMessage> getMessages(String threadId);

    void append(String threadId, String role, String content);
}
