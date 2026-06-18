package com.example.financeagent.runtime;

public class PromptMessages {

    private final String system;
    private final String user;

    public PromptMessages(String system, String user) {
        this.system = system;
        this.user = user;
    }

    public String getSystem() {
        return system;
    }

    public String getUser() {
        return user;
    }
}
