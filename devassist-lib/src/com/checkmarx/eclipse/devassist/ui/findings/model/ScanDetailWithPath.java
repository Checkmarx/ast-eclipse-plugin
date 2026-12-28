package com.checkmarx.eclipse.devassist.ui.findings.model;

import java.util.Objects;

import com.checkmarx.eclipse.devassist.model.ScanIssue;

/**
 * Represents a scan issue with its associated file path.
 * Used as a leaf node in the findings tree.
 */
public class ScanDetailWithPath {

    private final ScanIssue detail;
    private final String filePath;
    private final FileNodeLabel parentNode;

    public ScanDetailWithPath(ScanIssue detail, String filePath, FileNodeLabel parentNode) {
        this.detail = detail;
        this.filePath = filePath;
        this.parentNode = parentNode;
    }

    public FileNodeLabel getParentNode() {
        return parentNode;
    }

    public ScanIssue getDetail() {
        return detail;
    }

    public String getFilePath() {
        return filePath;
    }

    /**
     * Value-based identity so JFace can reuse existing tree items on refresh().
     */
    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (obj == null || getClass() != obj.getClass()) {
            return false;
        }
        ScanDetailWithPath other = (ScanDetailWithPath) obj;
        if (!Objects.equals(filePath, other.filePath)) {
            return false;
        }
        if (detail == other.detail) {
            return true;
        }
        if (detail == null || other.detail == null) {
            return false;
        }
        return Objects.equals(detail.getScanIssueId(), other.detail.getScanIssueId())
                && Objects.equals(detail.getTitle(), other.detail.getTitle())
                && Objects.equals(detail.getSeverity(), other.detail.getSeverity())
                && Objects.equals(detail.getProblematicLineNumber(), other.detail.getProblematicLineNumber());
    }

    @Override
    public int hashCode() {
        if (detail == null) {
            return Objects.hash(filePath);
        }
        return Objects.hash(filePath, detail.getScanIssueId(), detail.getTitle(), detail.getSeverity(),
                detail.getProblematicLineNumber());
    }

    @Override
    public String toString() {
        return detail != null ? detail.getTitle() : "Unknown";
    }
}
