package com.example.financeagent.domain;

import java.util.ArrayList;
import java.util.List;

public class ChatResponse {

    private String threadId;
    private IntentType intent;
    private MetricActionType metricAction;
    private String answer;
    private List<Citation> citations = new ArrayList<Citation>();
    private boolean needsClarification;
    private ClarificationRequest clarification;
    private boolean refused;
    private String refusalReason;
    private String traceId;

    public String getThreadId() {
        return threadId;
    }

    public void setThreadId(String threadId) {
        this.threadId = threadId;
    }

    public IntentType getIntent() {
        return intent;
    }

    public void setIntent(IntentType intent) {
        this.intent = intent;
    }

    public MetricActionType getMetricAction() {
        return metricAction;
    }

    public void setMetricAction(MetricActionType metricAction) {
        this.metricAction = metricAction;
    }

    public String getAnswer() {
        return answer;
    }

    public void setAnswer(String answer) {
        this.answer = answer;
    }

    public List<Citation> getCitations() {
        return citations;
    }

    public void setCitations(List<Citation> citations) {
        this.citations = citations;
    }

    public boolean isNeedsClarification() {
        return needsClarification;
    }

    public void setNeedsClarification(boolean needsClarification) {
        this.needsClarification = needsClarification;
    }

    public ClarificationRequest getClarification() {
        return clarification;
    }

    public void setClarification(ClarificationRequest clarification) {
        this.clarification = clarification;
    }

    public boolean isRefused() {
        return refused;
    }

    public void setRefused(boolean refused) {
        this.refused = refused;
    }

    public String getRefusalReason() {
        return refusalReason;
    }

    public void setRefusalReason(String refusalReason) {
        this.refusalReason = refusalReason;
    }

    public String getTraceId() {
        return traceId;
    }

    public void setTraceId(String traceId) {
        this.traceId = traceId;
    }
}
