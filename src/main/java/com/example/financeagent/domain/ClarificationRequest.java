package com.example.financeagent.domain;

import java.util.ArrayList;
import java.util.List;

public class ClarificationRequest {

    private String reason;
    private List<String> missingFields = new ArrayList<String>();

    public ClarificationRequest() {
    }

    public ClarificationRequest(String reason, List<String> missingFields) {
        this.reason = reason;
        this.missingFields = new ArrayList<String>(missingFields);
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public List<String> getMissingFields() {
        return missingFields;
    }

    public void setMissingFields(List<String> missingFields) {
        this.missingFields = missingFields;
    }
}
