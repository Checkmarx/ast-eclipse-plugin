package checkmarx.ast.eclipse.plugin.tests.unit.properties;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.checkmarx.eclipse.common.preferences.SeverityThreshold;

class SeverityThresholdTest {

    @Test
    void defaultIsHigh() {
        assertSame(SeverityThreshold.HIGH, SeverityThreshold.DEFAULT);
    }

    @Test
    void levelsAreOrderedFromCriticalToInfo() {
        assertEquals(List.of(SeverityThreshold.CRITICAL, SeverityThreshold.HIGH, SeverityThreshold.MEDIUM,
                SeverityThreshold.LOW, SeverityThreshold.INFO), List.of(SeverityThreshold.values()));
    }

    @Test
    void cliValueIsLowerCase() {
        assertEquals("critical", SeverityThreshold.CRITICAL.getCliValue());
        assertEquals("high", SeverityThreshold.HIGH.getCliValue());
        assertEquals("medium", SeverityThreshold.MEDIUM.getCliValue());
        assertEquals("low", SeverityThreshold.LOW.getCliValue());
        assertEquals("info", SeverityThreshold.INFO.getCliValue());
    }

    @Test
    void labelsAreDisplayNames() {
        assertEquals("Critical", SeverityThreshold.CRITICAL.getLabel());
        assertEquals("Info", SeverityThreshold.INFO.getLabel());
        assertEquals("High", SeverityThreshold.HIGH.toString());
    }

    @Test
    void fromValueIsCaseInsensitiveAndTrims() {
        assertSame(SeverityThreshold.MEDIUM, SeverityThreshold.fromValue("medium"));
        assertSame(SeverityThreshold.MEDIUM, SeverityThreshold.fromValue("MEDIUM"));
        assertSame(SeverityThreshold.LOW, SeverityThreshold.fromValue("  Low "));
        assertSame(SeverityThreshold.INFO, SeverityThreshold.fromValue("info"));
    }

    @Test
    void fromValueFallsBackToDefaultForMissingOrInvalid() {
        assertSame(SeverityThreshold.DEFAULT, SeverityThreshold.fromValue(null));
        assertSame(SeverityThreshold.DEFAULT, SeverityThreshold.fromValue(""));
        assertSame(SeverityThreshold.DEFAULT, SeverityThreshold.fromValue("   "));
        assertSame(SeverityThreshold.DEFAULT, SeverityThreshold.fromValue("not-a-level"));
        assertSame(SeverityThreshold.DEFAULT, SeverityThreshold.fromValue("malicious"));
    }

    @Test
    void fromLabelMatchesDropDownEntries() {
        for (SeverityThreshold level : SeverityThreshold.values()) {
            assertSame(level, SeverityThreshold.fromLabel(level.getLabel()));
        }
        assertSame(SeverityThreshold.DEFAULT, SeverityThreshold.fromLabel(""));
    }

    @Test
    void includedLabelsListThisLevelAndEverythingMoreSevere() {
        assertEquals(List.of("Critical"), SeverityThreshold.CRITICAL.getIncludedLabels());
        assertEquals(List.of("Critical", "High"), SeverityThreshold.HIGH.getIncludedLabels());
        assertEquals(List.of("Critical", "High", "Medium", "Low", "Info"),
                SeverityThreshold.INFO.getIncludedLabels());
    }

    @Test
    void highReportsCriticalAndHighOnly() {
        SeverityThreshold high = SeverityThreshold.HIGH;
        assertTrue(high.includes("CRITICAL"));
        assertTrue(high.includes("High"));
        assertFalse(high.includes("medium"));
        assertFalse(high.includes("LOW"));
        assertFalse(high.includes("Info"));
    }

    @Test
    void infoReportsEverything() {
        for (String severity : new String[] { "critical", "high", "medium", "low", "info" }) {
            assertTrue(SeverityThreshold.INFO.includes(severity), severity);
        }
    }

    @Test
    void criticalReportsOnlyCritical() {
        assertTrue(SeverityThreshold.CRITICAL.includes("critical"));
        assertFalse(SeverityThreshold.CRITICAL.includes("high"));
    }

    @Test
    void missingOrUnrecognisedSeverityIsAlwaysIncluded() {
        // Malicious, OK and Unknown are not threshold levels, so the threshold never hides them.
        for (SeverityThreshold level : SeverityThreshold.values()) {
            assertTrue(level.includes(null), level + " null");
            assertTrue(level.includes(""), level + " empty");
            assertTrue(level.includes("   "), level + " blank");
            assertTrue(level.includes("MALICIOUS"), level + " malicious");
            assertTrue(level.includes("OK"), level + " ok");
            assertTrue(level.includes("UNKNOWN"), level + " unknown");
        }
    }
}
