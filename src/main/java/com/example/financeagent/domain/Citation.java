package com.example.financeagent.domain;

import java.util.ArrayList;
import java.util.List;

public class Citation {

    private String documentId;
    private String documentName;
    private List<String> titlePath = new ArrayList<String>();
    private String snippet;

    public Citation() {
    }

    public Citation(String documentId, String documentName, List<String> titlePath, String snippet) {
        this.documentId = documentId;
        this.documentName = documentName;
        this.titlePath = new ArrayList<String>(titlePath);
        this.snippet = snippet;
    }

    public String getDocumentId() {
        return documentId;
    }

    public void setDocumentId(String documentId) {
        this.documentId = documentId;
    }

    public String getDocumentName() {
        return documentName;
    }

    public void setDocumentName(String documentName) {
        this.documentName = documentName;
    }

    public List<String> getTitlePath() {
        return titlePath;
    }

    public void setTitlePath(List<String> titlePath) {
        this.titlePath = titlePath;
    }

    public String getSnippet() {
        return snippet;
    }

    public void setSnippet(String snippet) {
        this.snippet = snippet;
    }
}
