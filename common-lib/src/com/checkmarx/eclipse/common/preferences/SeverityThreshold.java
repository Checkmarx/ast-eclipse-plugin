package com.checkmarx.eclipse.common.preferences;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Dev Assist severity threshold: the lowest severity the realtime scanners report.
 * <p>
 * The threshold is a single minimum level, ordered {@code CRITICAL > HIGH > MEDIUM > LOW}.
 * Choosing a level reports that level and everything more severe (the default {@link #HIGH} reports
 * Critical and High). The value is passed to the Checkmarx CLI as {@code --severity-threshold}, which
 * does the filtering and always keeps Malicious, OK and Unknown results; those are not threshold
 * levels and are not part of this enum.
 */
public enum SeverityThreshold {

    CRITICAL("Critical"),
    HIGH("High"),
    MEDIUM("Medium"),
    LOW("Low");

    /** Threshold used when nothing (or an invalid value) is stored. */
    public static final SeverityThreshold DEFAULT = HIGH;

    private final String label;

    SeverityThreshold(String label) {
        this.label = label;
    }

    /** Display name shown in the settings drop-down. */
    public String getLabel() {
        return label;
    }

    /** Lower-case value passed to the CLI as {@code --severity-threshold}. */
    public String getCliValue() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** Labels of this level and every more severe level, e.g. HIGH gives [Critical, High]. */
    public List<String> getIncludedLabels() {
        List<String> labels = new ArrayList<>();
        for (SeverityThreshold level : values()) {
            if (level.ordinal() <= ordinal()) {
                labels.add(level.label);
            }
        }
        return labels;
    }

    /**
     * Whether a finding with the given severity is shown at this threshold. A missing or
     * unrecognised severity (for example Malicious, OK or Unknown) is always included.
     */
    public boolean includes(String severity) {
        if (severity == null || severity.trim().isEmpty()) {
            return true;
        }
        if ("info".equalsIgnoreCase(severity.trim())) {
            return false; // Info is below the lowest threshold (Low), so it is never shown
        }
        SeverityThreshold level = find(severity);
        return level == null || level.ordinal() <= ordinal();
    }

    /** Parses a stored value (case-insensitive); a missing or invalid value gives {@link #DEFAULT}. */
    public static SeverityThreshold fromValue(String value) {
        if (value == null || value.trim().isEmpty()) {
            return DEFAULT;
        }
        SeverityThreshold level = find(value);
        return level != null ? level : DEFAULT;
    }

    /** Finds the drop-down entry with the given label, or {@link #DEFAULT} when there is none. */
    public static SeverityThreshold fromLabel(String label) {
        return fromValue(label);
    }

    private static SeverityThreshold find(String value) {
        String trimmed = value.trim();
        for (SeverityThreshold level : values()) {
            if (level.name().equalsIgnoreCase(trimmed)) {
                return level;
            }
        }
        return null;
    }

    @Override
    public String toString() {
        return label;
    }
}
