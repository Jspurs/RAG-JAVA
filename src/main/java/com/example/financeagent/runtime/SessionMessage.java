package com.example.financeagent.runtime;

public class SessionMessage {

    private final String role;
    private final String content;

    public SessionMessage(String role, String content) {
        this.role = role;
        this.content = content;
    }

    public String getRole() {
        return role;
    }

    public String getContent() {
        return content;
    }
}
